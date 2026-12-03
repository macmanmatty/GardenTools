package com.example.FruitTrees.NOAA;

import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.OpenMeteo.LocationResponses;
import com.example.FruitTrees.OpenStreetMap.OpenStreetLocationService;
import com.example.FruitTrees.WeatherConroller.WeatherRequest;
import com.example.FruitTrees.WeatherConroller.WeatherResponse.WeatherResponse;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessorService;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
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

    public NOAAService(
            NOAAHTTPRequest noaahttpRequest,
            WeatherProcessorService weatherProcessorService,
            OpenStreetLocationService openStreetLocationService) {

        this.noaahttpRequest = noaahttpRequest;
        this.weatherProcessorService = weatherProcessorService;
        this.openStreetLocationService = openStreetLocationService;
    }

    /**
     * Retrieves NOAA weather data and executes the
     * requested weather processors.
     *
     * @param locationResponses existing location responses
     * @param weatherRequest weather request
     * @return processed weather response, or null if no data
     *         is returned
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

        NOAALocationResponse noaaLocationResponse =
                makeRequest(weatherRequest);

        if (noaaLocationResponse == null) {
            return null;
        }

        locationResponses.getLocationResponses()
                .add(noaaLocationResponse);

        return weatherProcessorService.processData(
                weatherRequest,
                locationResponses
        );
    }

    /**
     * Retrieves a single NOAA location response containing
     * hourly and daily observations.
     *
     * @param weatherRequest weather request
     * @return NOAA location response, or null if no data
     *         is returned
     * @throws IOException if the NOAA request fails
     */
    private NOAALocationResponse makeRequest(
            WeatherRequest weatherRequest)
            throws IOException {

        Location location = weatherRequest.getLocation();

        NOAALocationResponse noaaLocationResponse;

        try {

            noaaLocationResponse =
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

        if (noaaLocationResponse == null) {
            return null;
        }

        if (weatherRequest.isPopulateLocationData()) {
            openStreetLocationService.populateLocationData(
                    noaaLocationResponse.getLocation()
            );
        }

        return noaaLocationResponse;
    }
}