
package com.example.FruitTrees.NOAA;
import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.Utilities.DataUtilities;
import com.example.FruitTrees.WeatherConroller.WeatherRequest;
import com.example.FruitTrees.WeatherProcessor.DataFrequency;
import com.fasterxml.jackson.databind.JsonNode;
import com.google.common.util.concurrent.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import java.net.URI;
import java.time.LocalDate;
import java.util.*;
import java.util.logging.Logger;
@Service
public class NOAAHTTPRequest {
    private static final Logger LOGGER =
            Logger.getLogger(NOAAHTTPRequest.class.getName());
    private final RestTemplate restTemplate = new RestTemplate();
    private final NOAANormalizer normalizer;
    private final RateLimiter limiter;
    private final String noaaUrl;
    public NOAAHTTPRequest(
            NOAANormalizer normalizer,
            @Value("${noaa.api.rate-limit}") double rateLimit,
            @Value("${noaa.url}") String noaaUrl) {
        this.normalizer = normalizer;
        this.limiter = RateLimiter.create(rateLimit);
        this.noaaUrl = noaaUrl;
    }
    @Cacheable(
            value = "noaaDataCache",
            key = "#location.getLatitude() + ':'"
                    + " + #location.getLongitude() + ':'"
                    + " + #location.getNoaaStations().toString() + ':'"
                    + " + #weatherRequest.getHourlyDataTypes().toString() + ':'"
                    + " + #weatherRequest.getStartDate() + ':'"
                    + " + #weatherRequest.getEndDate() + ':'"
                    + " + #weatherRequest.getTemperatureUnit()",
            unless = "#result == null"
    )
    public NOAALocationResponse makeLocationRequest(
            Location location,
            WeatherRequest weatherRequest) {

        Objects.requireNonNull(location, "Location is required");
        Objects.requireNonNull(weatherRequest, "WeatherRequest is required");

        LocalDate startDate = LocalDate.parse(
                weatherRequest.getStartDate()
        );

        LocalDate endDate = LocalDate.parse(
                weatherRequest.getEndDate()
        );

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "NOAA start date must not be after end date"
            );
        }

        Map<String, NOAAStation> stations =
                location.getNoaaStations();

        if (stations == null || stations.isEmpty()) {
            return null;
        }

        Map<String, Set<String>> hourlyStations =
                groupStations(stations, weatherRequest, false);

        Map<String, Set<String>> dailyStations =
                groupStations(stations, weatherRequest, true);

        boolean useFahrenheit =
                !isCelsius(weatherRequest.temperatureUnit);

        NOAADataMap hourlyData = retrieveData(
                hourlyStations,
                startDate,
                endDate,
                useFahrenheit,
                false
        );

        NOAADataMap dailyData = retrieveData(
                dailyStations,
                startDate,
                endDate,
                useFahrenheit,
                true
        );



        if (hourlyData == null && dailyData == null) {
            LOGGER.warning("NOAA returned no usable observations");
            return null;
        }

        NOAALocationResponse response = new NOAALocationResponse();

        response.setLocation(location);
        response.setNoaaHourlyDataMap(hourlyData);
        response.setNoaaDailyDataMap(dailyData);

        response.getData().keySet().forEach(
                type -> response.getDataFrequency()
                        .put(DataUtilities.toOpenMeteoDatatype(type), DataFrequency.HOURLY)
        );

        response.getDailyData().keySet().forEach(
                type -> response.getDataFrequency()
                        .put(DataUtilities.toOpenMeteoDatatype(type), DataFrequency.DAILY)
        );

        return response;
    }
    private NOAADataMap retrieveData(
            Map<String, Set<String>> stationDataTypes,
            LocalDate startDate,
            LocalDate endDate,
            boolean useFahrenheit,
            boolean daily) {

        if (stationDataTypes.isEmpty()) {
            return null;
        }

        List<NOAAWeatherRecord> allData = new ArrayList<>();

        for (Map.Entry<String, Set<String>> entry :
                stationDataTypes.entrySet()) {

            String stationId = entry.getKey();
            Set<String> dataTypes = entry.getValue();

            LocalDate chunkStart = startDate;

            while (!chunkStart.isAfter(endDate)) {

                LocalDate chunkEnd = chunkStart
                        .withDayOfYear(1)
                        .plusYears(1)
                        .minusDays(1);

                if (chunkEnd.isAfter(endDate)) {
                    chunkEnd = endDate;
                }

                fetchDateRange(
                        stationId,
                        dataTypes,
                        chunkStart,
                        chunkEnd,
                        useFahrenheit,
                        daily,
                        allData
                );

                chunkStart = chunkEnd.plusDays(1);
            }
        }

        if (allData.stream().noneMatch(
                record -> Double.isFinite(record.getValue()))) {

            return null;
        }

        NOAADataMap result = new NOAADataMap();
            result.addRecords(allData);



        if (daily) {
            normalizer.normalizeDaily(result, startDate, endDate);

        } else {
            normalizer.normalizeHourly(result, startDate, endDate);
        }

        return result;
    }
    private Map<String, Set<String>> groupStations(
            Map<String, NOAAStation> stations,
            WeatherRequest request,
            boolean daily) {

        Map<String, Set<String>> grouped =
                new LinkedHashMap<>();

        Map<String, NOAAStation> normalizedStations =
                new HashMap<>();

        stations.forEach((type, station) -> {
            if (type != null) {
                normalizedStations.put(
                        type.trim().toUpperCase(Locale.ROOT),
                        station
                );
            }
        });

        for (String type : request.getHourlyDataTypes()) {

            if (type == null || type.isBlank()) {
                continue;
            }

            boolean dailyType = DataUtilities.getDailyDefault(type);

            if (dailyType != daily) {
                continue;
            }

            String noaaType =
                    DataUtilities.toNOAADatatype(type, dailyType);

            if (noaaType == null || noaaType.isBlank()) {
                continue;
            }

            noaaType = noaaType.trim().toUpperCase(Locale.ROOT);

            NOAAStation station = normalizedStations.get(noaaType);

            if (station == null
                    || station.getStationId() == null
                    || station.getStationId().isBlank()) {

                LOGGER.warning(
                        "No NOAA station selected for " + noaaType
                );

                continue;
            }

            grouped.computeIfAbsent(
                    station.getStationId().trim(),
                    key -> new LinkedHashSet<>()
            ).add(noaaType);
        }

        return grouped;
    }
    private void fetchDateRange(
            String stationId,
            Set<String> dataTypes,
            LocalDate startDate,
            LocalDate endDate,
            boolean useFahrenheit,
            boolean daily,
            List<NOAAWeatherRecord> allData) {

        URI uri = buildNoaaUrl(
                stationId,
                dataTypes,
                startDate,
                endDate,
                daily
        );

        limiter.acquire();

        LOGGER.info(
                "NOAA request: station=" + stationId
                        + ", daily=" + daily
                        + ", types=" + dataTypes
                        + ", start=" + startDate
                        + ", end=" + endDate
        );

        if (daily) {

            JsonNode results = restTemplate.getForObject(
                    uri,
                    JsonNode.class
            );

            if (results == null || !results.isArray()) {
                return;
            }

            for (JsonNode record : results) {

                allData.addAll(
                        convertDailyRecord(
                                record,
                                dataTypes,
                                useFahrenheit
                        )
                );
            }

            LOGGER.info(
                    "Retrieved " + results.size()
                            + " daily records from " + stationId
            );

        } else {

            NOAAGlobalHourlyRecord[] results =
                    restTemplate.getForObject(
                            uri,
                            NOAAGlobalHourlyRecord[].class
                    );

            if (results == null) {
                return;
            }

            for (NOAAGlobalHourlyRecord record : results) {

                allData.addAll(
                        convertRecord(
                                record,
                                dataTypes,
                                useFahrenheit
                        )
                );
            }

            LOGGER.info(
                    "Retrieved " + results.length
                            + " hourly records from " + stationId
            );
        }
    }
    private double convertDailyUnits(
            String dataType,
            double value,
            boolean useFahrenheit) {

        return switch (dataType) {

            case "TMAX", "TMIN", "TAVG" ->
                    useFahrenheit
                            ? value * 9.0 / 5.0 + 32.0
                            : value;

            default -> value;
        };
    }
    private List<NOAAWeatherRecord> convertDailyRecord(
            JsonNode raw,
            Set<String> dataTypes,
            boolean useFahrenheit) {

        List<NOAAWeatherRecord> records = new ArrayList<>();

        String date = raw.path("DATE").asText(null);
        String station = raw.path("STATION").asText(null);

        if (date == null || station == null) {
            return records;
        }

        for (String dataType : dataTypes) {

            JsonNode valueNode = raw.get(dataType);

            if (valueNode == null || valueNode.isNull()) {
                continue;
            }

            String attributes = raw.path(
                    dataType + "_ATTRIBUTES"
            ).asText("");

            String[] flags = attributes.split(",", -1);

            // The second daily attribute is the quality flag.
            if (flags.length > 1 && !flags[1].isBlank()) {
                continue;
            }

            try {

                double value = Double.parseDouble(
                        valueNode.asText()
                );

                if (!Double.isFinite(value)) {
                    continue;
                }

                value = convertDailyUnits(
                        dataType,
                        value,
                        useFahrenheit
                );

                NOAAWeatherRecord record =
                        new NOAAWeatherRecord();

                record.setDate(date);
                record.setStation(station);
                record.setDatatype(dataType);
                record.setValue(value);
                record.setAttributes(attributes);

                records.add(record);

            } catch (NumberFormatException e) {

                LOGGER.warning(
                        "Invalid NOAA daily " + dataType
                                + " value: " + valueNode.asText()
                );
            }
        }

        return records;
    }
    /**
     * Converts only the data types assigned to this station.
     */
    private List<NOAAWeatherRecord> convertRecord(
            NOAAGlobalHourlyRecord raw,
            Set<String> dataTypes,
            boolean useFahrenheit) {
        List<NOAAWeatherRecord> records = new ArrayList<>();
        if (dataTypes.contains("TMP")) {
            addMeasurement(
                    records,
                    raw,
                    "TMP",
                    raw.getTemperature(),
                    useFahrenheit
            );
        }
        if (dataTypes.contains("DEW")) {
            addMeasurement(
                    records,
                    raw,
                    "DEW",
                    raw.getDewPoint(),
                    useFahrenheit
            );
        }
        return records;
    }
    /**
     * Decodes a NOAA temperature or dew point observation.
     */
    private void addMeasurement(
            List<NOAAWeatherRecord> records,
            NOAAGlobalHourlyRecord raw,
            String dataType,
            String encodedValue,
            boolean useFahrenheit) {
        if (encodedValue == null || encodedValue.isBlank()) {
            return;
        }
        String[] parts = encodedValue.split(",");
        if (parts.length < 2) {
            return;
        }
        try {
            int encoded = Integer.parseInt(parts[0].trim());
            if (Math.abs(encoded) == 9999) {
                return;
            }
            String qualityFlag = parts[1].trim();
            if (!qualityFlag.equals("1")
                    && !qualityFlag.equals("5")) {
                return;
            }
            double value = encoded / 10.0;
            if (useFahrenheit) {
                value = value * 9.0 / 5.0 + 32.0;
            }
            NOAAWeatherRecord record = new NOAAWeatherRecord();
            record.setDate(raw.getDate());
            record.setStation(raw.getStation());
            record.setDatatype(dataType);
            record.setValue(value);
            record.setAttributes(qualityFlag);
            records.add(record);
        } catch (NumberFormatException e) {
            LOGGER.warning(
                    "Invalid NOAA " + dataType
                            + " value: " + encodedValue
            );
        }
    }
    private URI buildNoaaUrl(
            String stationId,
            Set<String> dataTypes,
            LocalDate startDate,
            LocalDate endDate,
            boolean daily) {

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(noaaUrl)
                .queryParam(
                        "dataset",
                        daily ? "daily-summaries" : "global-hourly"
                )
                .queryParam("stations", stationId)
                .queryParam("startDate", startDate)
                .queryParam("endDate", endDate)
                .queryParam("dataTypes", String.join(",", dataTypes))
                .queryParam("format", "json");

        if (daily) {
            builder.queryParam("units", "metric");
            builder.queryParam("includeAttributes", true);
        }

        return builder.build()
                .encode()
                .toUri();
    }
    private boolean isCelsius(String unit) {
        return unit != null
                && (unit.equalsIgnoreCase("celsius")
                || unit.equalsIgnoreCase("c"));
    }
}
