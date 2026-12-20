package com.example.FruitTrees.Utilities;

import java.util.Locale;
import java.util.Set;

public final class WeatherWarnings {

    private WeatherWarnings() {
    }

    public static final String NOAA_RAINFALL_WARNING =
            "NOAA rainfall values represent total precipitation, "
            + "including the liquid water equivalent of snow "
            + "and other frozen precipitation.";

    private static final Set<String> RAINFALL_TYPES = Set.of(
            "rain",
            "rainfall",
            "rain_sum",
            "daily_rain",
            "daily_rainfall",
            "daily rain",
            "daily rainfall"
    );

    public static boolean isNoaaRainfall(String dataSource,
                                         String dataType) {

        return "NOAA".equalsIgnoreCase(dataSource)
                && dataType != null
                && RAINFALL_TYPES.contains(
                        dataType.trim().toLowerCase(Locale.ROOT)
                );
    }
}