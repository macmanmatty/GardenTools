package com.example.FruitTrees.WeatherProcessor;
import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.OpenMeteo.*;
import com.example.FruitTrees.Utilities.DataUtilities;
import com.example.FruitTrees.Utilities.WeatherWarnings;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.WeatherProcessor;
import com.example.FruitTrees.WeatherConroller.HourlyWeatherProcessRequest;
import com.example.FruitTrees.WeatherConroller.WeatherResponse.LocationWeatherResponse;
import com.example.FruitTrees.WeatherConroller.WeatherRequest;
import com.example.FruitTrees.WeatherConroller.WeatherResponse.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;


@Service
public class WeatherProcessorService {
    private static final Logger log = LoggerFactory.getLogger(WeatherProcessorService.class);
    WeatherProcessorFactory weatherProcessorFactory;
    OpenMeteoHTTPRequest openMeteoHTTPRequest;
    public WeatherProcessorService(@Autowired WeatherProcessorFactory weatherProcessorFactory, OpenMeteoHTTPRequest openMeteoHTTPRequest) {
        this.weatherProcessorFactory = weatherProcessorFactory;
        this.openMeteoHTTPRequest = openMeteoHTTPRequest;
    }
    /**
     *  processes hourly weather data
     * @param weatherRequest the weather request object
     * @param responses the data from the open meteo API call for each location specified
     *  in the WeatherRequest Object
     * @return WeatherResponse object containing all of the processed data from the processors
     */
    public WeatherResponse processData(WeatherRequest weatherRequest, LocationResponses responses) {
        List<LocationResponse> locationResponses=responses.getLocationResponses();
        WeatherResponse weatherResponse = new WeatherResponse();
        for(LocationResponse locationResponse: locationResponses) {
          processLocationData(locationResponse, weatherRequest, weatherResponse);
        }
        return weatherResponse;
    }

    /**
     * processes the data for each individual location specified in the WeatherRequest Object
     * @param locationResponse the location response object holding the location object and
     *  open meteo data for that location
     * @param weatherRequest The WeatherRequest Object
     * @param weatherResponse  The WeatherResponse object to add all of  processed data from the processors to
     * @return WeatherResponse object containing all the processed data from the processors
     */
    private WeatherResponse processLocationData(
            LocationResponse locationResponse,
            WeatherRequest weatherRequest,
            WeatherResponse weatherResponse) {

        Location location = locationResponse.getLocation();

        LocationWeatherResponse locationWeatherResponse =
                new LocationWeatherResponse();

        locationWeatherResponse.setLocation(location);

        String name = location.getName()
                + " At: Lat: " + location.getLatitude()
                + " Lon: " + location.getLongitude();

        weatherResponse.getLocationWeatherResponses()
                .put(name, locationWeatherResponse);

        String text = "Values For Location: " + location.getName();

        locationWeatherResponse.getLocationResponses().add(text);

        List<HourlyWeatherProcessRequest> hourlyWeatherProcessRequests =
                weatherRequest.getHourlyWeatherProcessRequests();

        List<WeatherProcessor> hourlyProcessors = new ArrayList<>();
        List<WeatherProcessor> dailyProcessors = new ArrayList<>();

        Map<String, DataFrequency> dataFrequency =
                locationResponse.getDataFrequency();

        for (HourlyWeatherProcessRequest hourlyWeatherProcessRequest :
                hourlyWeatherProcessRequests) {

            WeatherProcessor weatherProcessor =
                    weatherProcessorFactory.createProcessor(
                            hourlyWeatherProcessRequest,
                            locationWeatherResponse
                    );

            log.info("Started processing of {} for {}",
                    weatherProcessor.getProcessorName(),
                    location.getName());

            List<HourlyWeatherProcessRequest> dependentWeatherProcessors =
                    weatherProcessor.getHourlyWeatherProcessRequests();

            for (HourlyWeatherProcessRequest dependentWeatherProcessorRequest :
                    dependentWeatherProcessors) {

                WeatherProcessor dependentWeatherProcessor =
                        weatherProcessorFactory.createProcessor(
                                dependentWeatherProcessorRequest,
                                locationWeatherResponse
                        );

                addProcessor(
                        dependentWeatherProcessor,
                        dataFrequency,
                        hourlyProcessors,
                        dailyProcessors
                );
            }

            addProcessor(
                    weatherProcessor,
                    dataFrequency,
                    hourlyProcessors,
                    dailyProcessors
            );
        }

        if (!hourlyProcessors.isEmpty()) {
            processWeather(
                    locationResponse.getTime(),
                    hourlyProcessors,
                    locationResponse.getData()
            );
        }

        if (!dailyProcessors.isEmpty()) {
            processWeather(
                    locationResponse.getDailyTime(),
                    dailyProcessors,
                    locationResponse.getDailyData()
            );
        }

        return weatherResponse;
    }

    public  void rainWarningCheck(HourlyWeatherProcessRequest hourlyWeatherProcessRequest, LocationResponse locationResponse, LocationWeatherResponse locationWeatherResponse){

        String requestedType = hourlyWeatherProcessRequest
                .getHourlyDataType().trim().toLowerCase(Locale.ROOT);

        if ("NOAA".equalsIgnoreCase(locationResponse.getDataSource())
                && Set.of("rain", "rainfall", "rain_sum",
                        "daily_rain", "daily_rainfall",
                        "daily rain", "daily rainfall")
                .contains(requestedType)) {

            locationWeatherResponse.getWarnings().add(
                    WeatherWarnings.NOAA_RAINFALL_WARNING
            );
        }
    }

    private void addProcessor(
            WeatherProcessor processor,
            Map<String, DataFrequency> dataFrequency,
            List<WeatherProcessor> hourlyProcessors,
            List<WeatherProcessor> dailyProcessors) {

        DataFrequency frequency =
                dataFrequency.get(processor.getDataType());

        if (frequency == DataFrequency.HOURLY) {

            processor.setDaily(false);
            hourlyProcessors.add(processor);

        } else if (frequency == DataFrequency.DAILY) {

            processor.setDaily(true);
            dailyProcessors.add(processor);

        } else {

            String warning = "No supported weather data available for "
                    + processor.getDataType();

            log.warn(warning);

            processor.getLocationWeatherResponse()
                    .getWarnings().add(warning);
        }

    }

    public void processWeather(
            LocalDateTime [] iso8601Times,
            List<WeatherProcessor> processors,
            Map<String, double []> seriesByType
    ) {
        final int sampleCount = iso8601Times.length;
        // De-dup & keep order stable
        List<WeatherProcessor> activeProcessors = new ArrayList<>(new LinkedHashSet<>(processors));

        // Run before() once per processor
        for (WeatherProcessor weatherProcessor : activeProcessors) {
            weatherProcessor.before();
        }
        processChunk(iso8601Times, activeProcessors, seriesByType);

        // Finalize once per processor
        for (WeatherProcessor processor : activeProcessors) {
            processor.after();
            if (processor.isCalculateMeanAverage())  processor.calculateMeanAverageValue();
            if (processor.isCalculateMedianAverage()) processor.calculateMedianAverageValue();
            if (processor.isCalculateMin())           processor.calculateMinValue();
            if (processor.isCalculateMax())           processor.calculateMaxValue();

            List<String> text = processor.getProcessedTextValues();
            processor.getLocationWeatherResponse().getLocationResponses().addAll(text);
            processor.getLocationWeatherResponse().getWarnings().addAll(processor.getWarnings());
        }
    }

    public void processChunk(
            LocalDateTime [] iso8601Times,
            List<WeatherProcessor> activeProcessors,
            Map<String, double []> seriesByType
    ) {
        final int sampleCount = iso8601Times.length;
        // De-dup & keep order stable

        // Walk hours once; fan out to processors
        for (int hourIndex = 0; hourIndex < sampleCount && !activeProcessors.isEmpty(); hourIndex++) {
            final LocalDateTime timestamp = iso8601Times[hourIndex];

            for (int p = 0; p < activeProcessors.size(); ) {
                WeatherProcessor weatherProcessor = activeProcessors.get(p);

                // Pull this processor's series; skip if missing or ragged
                double[] series = seriesByType.get(weatherProcessor.getDataType());
                if (series == null || hourIndex >= series.length) {
                    p++;
                    continue;
                }
                double value = series[hourIndex];
                weatherProcessor.processWeatherExternal(value, timestamp);
                p++;
            }
        }
    }

    public void streamProcessHoulyWeather(
            Location location,
            WeatherRequest request,
            List<WeatherProcessor> processors
    ) {
        // 1) lifecycle once
        List<WeatherProcessor> activeWeatherProcessors = new ArrayList<>(new LinkedHashSet<>(processors));
        for (WeatherProcessor p : activeWeatherProcessors) p.before();

        // 2) month-by-month over [startDate, endDate]
        LocalDate start = LocalDate.parse(request.getStartDate()); // "yyyy-MM-dd"
        LocalDate end   = LocalDate.parse(request.getEndDate());
        YearMonth yearMonthStart    = YearMonth.from(start);
        YearMonth yearMonthEnd  = YearMonth.from(end);

        while (!yearMonthStart.isAfter(yearMonthEnd)) {
            LocalDate sliceStart = yearMonthStart.atDay(1);
            LocalDate sliceEnd   = yearMonthStart.atEndOfMonth();
            if (sliceStart.isBefore(start)) sliceStart = start;
            if (sliceEnd.isAfter(end))      sliceEnd   = end;

            // 3) fetch one month (your cached method)
            OpenMeteoLocationResponse openMeteoLocationResponse =openMeteoHTTPRequest.makeLocationRequest(
                    location,
                    sliceStart.toString(),   // "yyyy-MM-dd"
                    sliceEnd.toString(),
                    request
            );

            if (openMeteoLocationResponse != null && openMeteoLocationResponse.getOpenMeteoResponse().hourly != null && openMeteoLocationResponse.getOpenMeteoResponse().hourly.time != null && !openMeteoLocationResponse.getOpenMeteoResponse().hourly.time.isEmpty()) {
                // 4) normalize to primitives (UTC)
                LocalDateTime[] timesUtc = openMeteoLocationResponse.getTime();
                Map<String,double[]> series = openMeteoLocationResponse.getData();

                // 5) fan-out this month’s hours (pure CPU)
                processChunk(timesUtc, activeWeatherProcessors, series);
            }

            yearMonthStart = yearMonthStart.plusMonths(1);
        }

        // 6) finalize once
        for (WeatherProcessor p : activeWeatherProcessors) {
            p.after();
            if (p.isCalculateMeanAverage())   p.calculateMeanAverageValue();
            if (p.isCalculateMedianAverage()) p.calculateMedianAverageValue();
            if (p.isCalculateMin())           p.calculateMinValue();
            if (p.isCalculateMax())           p.calculateMaxValue();
            p.getLocationWeatherResponse().getLocationResponses().addAll(p.getProcessedTextValues());
        }
    }

    }
