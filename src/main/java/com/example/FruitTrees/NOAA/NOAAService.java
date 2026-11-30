package com.example.FruitTrees.NOAA;

import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.OpenMeteo.LocationResponses;
import com.example.FruitTrees.OpenStreetMap.OpenStreetLocationService;
import com.example.FruitTrees.WeatherConroller.HourlyWeatherProcessRequest;
import com.example.FruitTrees.WeatherConroller.RequestValidation;
import com.example.FruitTrees.WeatherConroller.WeatherRequest;
import com.example.FruitTrees.WeatherConroller.WeatherResponse.WeatherResponse;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessorService;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.WeatherProvider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
public class NOAAService {

    private static final Logger LOGGER =
            Logger.getLogger(NOAAService.class.getName());

    private final NOAAHTTPRequest noaahttpRequest;
    private final WeatherProcessorService weatherProcessorService;
    private final OpenStreetLocationService openStreetLocationService;
    private final RequestValidation requestValidation;

    @Autowired
    public NOAAService(
            NOAAHTTPRequest noaahttpRequest,
            WeatherProcessorService weatherProcessorService,
            OpenStreetLocationService openStreetLocationService,
            RequestValidation requestValidation) {

        this.noaahttpRequest = noaahttpRequest;
        this.weatherProcessorService = weatherProcessorService;
        this.openStreetLocationService = openStreetLocationService;
        this.requestValidation = requestValidation;
    }

    /**
     * Retrieves NOAA weather data for the requested location
     * and executes the requested hourly weather processors.
     *
     * @param locationResponses existing location responses
     * @param weatherRequest weather request
     * @return processed weather response, or null if no data is returned
     */
    public WeatherResponse getData(
            LocationResponses locationResponses,
            WeatherRequest weatherRequest)
            throws IOException, InterruptedException {

        Objects.requireNonNull(
                locationResponses,
                "Location responses are required"
        );

        Objects.requireNonNull(
                weatherRequest,
                "Weather request is required"
        );

        Objects.requireNonNull(
                weatherRequest.getLocation(),
                "Location is required"
        );

        configureHourlyProcessors(weatherRequest);

        NOAALocationResponse noaaLocationResponse =
                makeRequest(weatherRequest);

        if (noaaLocationResponse == null) {
            return null;
        }

        locationResponses.getLocationResponses()
                .add(noaaLocationResponse);

        return weatherProcessorService.processHourlyData(
                weatherRequest,
                locationResponses
        );
    }

    /**
     * Configures the hourly weather processors to use NOAA
     * and extracts their required hourly data types.
     *
     * @param weatherRequest weather request
     */
    private void configureHourlyProcessors(
            WeatherRequest weatherRequest) {

        List<HourlyWeatherProcessRequest> processors =
                weatherRequest.getHourlyWeatherProcessRequests();

        if (processors == null || processors.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one hourly weather processor is required"
            );
        }

        weatherRequest.getHourlyDataTypes().clear();

        for (HourlyWeatherProcessRequest processor : processors) {

            processor.setDataProvider(WeatherProvider.NOAA);

            weatherRequest.getHourlyDataTypes()
                    .add(processor.getHourlyDataType());
        }
    }

    /**
     * Retrieves NOAA hourly weather data for the requested
     * location and constructs a NOAA location response.
     *
     * @param weatherRequest weather request
     * @return NOAA location response, or null if no data is returned
     * @throws IOException if the NOAA request fails
     */
    private NOAALocationResponse makeRequest(
            WeatherRequest weatherRequest)
            throws IOException {

        Location location = weatherRequest.getLocation();

        NOAAHourlyDataMap noaaHourlyDataMap;

        try {

            noaaHourlyDataMap =
                    noaahttpRequest.makeLocationRequest(
                            location,
                            weatherRequest
                    );

        } catch (RestClientException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "NOAA request failed",
                    e
            );

            throw new IOException("NOAA request failed", e);
        }

        if (noaaHourlyDataMap == null) {
            return null;
        }

        NOAALocationResponse noaaLocationResponse =
                new NOAALocationResponse();

        noaaLocationResponse.setLocation(location);

        noaaLocationResponse.setNoaaHourlyDataMap(
                noaaHourlyDataMap
        );

        if (weatherRequest.isPopulateLocationData()) {
            openStreetLocationService.populateLocationData(location);
        }

        return noaaLocationResponse;
    }
}