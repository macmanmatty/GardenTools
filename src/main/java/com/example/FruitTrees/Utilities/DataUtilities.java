package com.example.FruitTrees.Utilities;
import com.example.FruitTrees.NOAA.NOAAStationType;
import com.example.FruitTrees.OpenMeteo.OpenMeteoResponse;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.WeatherProvider;

import java.util.*;
import java.util.function.BiConsumer;
public class DataUtilities {
    private  DataUtilities() {
    }
    public static Map<String, double[]> getAllHourlyData(OpenMeteoResponse response) {
        OpenMeteoResponse.Hourly data = response.hourly;
        Map<String, List<? extends Number>> rawData = new HashMap<>();
        BiConsumer<String, List<? extends Number>> putIfNotNull =
                (key, value) -> { if (value != null) rawData.put(key, value); };
        putIfNotNull.accept("temperature_2m", data.temperature_2m);
        putIfNotNull.accept("relative_humidity_2m", data.relative_humidity_2m);
        putIfNotNull.accept("dew_point_2m", data.dew_point_2m);
        putIfNotNull.accept("apparent_temperature", data.apparent_temperature);
        putIfNotNull.accept("precipitation", data.precipitation);
        putIfNotNull.accept("rain", data.rain);
        putIfNotNull.accept("snowfall", data.snowfall);
        putIfNotNull.accept("snow_depth", data.snow_depth);
        putIfNotNull.accept("weather_code", data.weather_code);
        putIfNotNull.accept("pressure_msl", data.pressure_msl);
        putIfNotNull.accept("surface_pressure", data.surface_pressure);
        putIfNotNull.accept("cloud_cover", data.cloud_cover);
        putIfNotNull.accept("cloud_cover_low", data.cloud_cover_low);
        putIfNotNull.accept("cloud_cover_mid", data.cloud_cover_mid);
        putIfNotNull.accept("cloud_cover_high", data.cloud_cover_high);
        putIfNotNull.accept("et0_fao_evapotranspiration", data.et0_fao_evapotranspiration);
        putIfNotNull.accept("vapour_pressure_deficit", data.vapour_pressure_deficit);
        putIfNotNull.accept("wind_speed_10m", data.wind_speed_10m);
        putIfNotNull.accept("wind_speed_100m", data.wind_speed_100m);
        putIfNotNull.accept("wind_direction_10m", data.wind_direction_10m);
        putIfNotNull.accept("wind_direction_100m", data.wind_direction_100m);
        putIfNotNull.accept("wind_gusts_10m", data.wind_gusts_10m);
        putIfNotNull.accept("soil_moisture_0_to_7cm", data.soil_moisture_0_to_7cm);
        putIfNotNull.accept("soil_temperature_0_to_7cm", data.soil_temperature_0_to_7cm);
        putIfNotNull.accept("soil_temperature_7_to_28cm", data.soil_temperature_7_to_28cm);
        putIfNotNull.accept("soil_moisture_7_to_28cm", data.soil_moisture_7_to_28cm);
        putIfNotNull.accept("soil_moisture_28_to_100cm", data.soil_moisture_28_to_100cm);
        putIfNotNull.accept("soil_temperature_28_to_100cm", data.soil_temperature_28_to_100cm);
        putIfNotNull.accept("soil_moisture_100_to_255cm", data.soil_moisture_100_to_255cm);
        putIfNotNull.accept("soil_temperature_100_to_255cm", data.soil_temperature_100_to_255cm);
        Map<String, double[]> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<? extends Number>> entry : rawData.entrySet()) {
            List<? extends Number> list = entry.getValue();
            if (list != null) {
                double[] arr = list.stream()
                        .mapToDouble(Number::doubleValue)
                        .toArray();
                result.put(entry.getKey(), arr);
            }
        }
        return result;
    }
    public static boolean getDailyDefault( WeatherProvider weatherProvider, String field) {
        if (weatherProvider == WeatherProvider.OPEN_METEO) {
            return false;
        }
        else{
            return getDailyDefault(field);
        }


    }
    public static boolean getDailyDefault(String field) {
        if (field == null) {
            return false;
        }

        return switch (field.trim().toLowerCase(Locale.ROOT)) {

            // Precipitation
            case "rain", "rainfall", "precip", "precipitation",
                 "daily rain", "daily rainfall", "daily precipitation",
                 "daily_rain", "daily_rainfall", "daily_precip",
                 "daily_precipitation", "precipitation_sum",
                 "rain_sum", "prcp" -> true;

            // Snowfall
            case "snow", "snowfall", "daily snowfall",
                 "daily_snowfall", "snowfall_sum" -> true;

            // Snow Depth
            case "snow depth", "snow_depth", "daily snow depth",
                 "daily_snow_depth", "snwd" -> true;

            // Explicit Daily Temperature
            case "daily_max_temperature", "max_temperature",
                 "temperature_2m_max", "tmax",
                 "daily_min_temperature", "min_temperature",
                 "temperature_2m_min", "tmin",
                 "daily_avg_temperature", "daily_average_temperature",
                 "temperature_2m_mean", "tavg" -> true;

            // Explicit Daily Wind
            case "daily_wind_speed", "daily_average_wind_speed",
                 "awnd", "fastest_2min_wind_speed", "wsf2",
                 "fastest_5sec_wind_speed", "daily_max_wind_gust",
                 "wind_gusts_10m_max", "wsf5" -> true;

            // Multiday Precipitation
            case "multiday_precipitation", "mdpr",
                 "multiday_precipitation_days", "dapr" -> true;

            // Default to hourly
            default -> false;
        };
    }

    public static NOAAStationType getNOAAStationType(String field) {
        return getDailyDefault(field)
                ? NOAAStationType.DAILY
                : NOAAStationType.HOURLY;
    }

    public static  String getDataType(String field, WeatherProvider weatherProvider){
        switch (weatherProvider){
            case OPEN_METEO -> {
                return  toOpenMeteoDatatype(field);
            }
            case NOAA -> {
                return  toNOAADatatype(field, getDailyDefault(field));
            }
            default -> throw new IllegalArgumentException("Unsupported data provider " + weatherProvider);
        }

    }
    public static String toNOAADatatype(String field, boolean daily) {
        if (field == null) {
            return null;
        }

        String normalizedField = field.trim().toLowerCase(Locale.ROOT);

        if (daily) {
            return switch (normalizedField) {

                // Average Temperature
                case "temperature", "temp", "air_temperature",
                     "t2m", "temperature_2m", "2m_temperature",
                     "daily_avg_temperature", "daily_average_temperature",
                     "temperature_2m_mean", "tmp", "tavg" -> "TAVG";

                // Maximum Temperature
                case "daily_max_temperature", "max_temperature",
                     "temperature_2m_max", "tmax" -> "TMAX";

                // Minimum Temperature
                case "daily_min_temperature", "min_temperature",
                     "temperature_2m_min", "tmin" -> "TMIN";

                // Precipitation
                case "rain", "rainfall", "precip", "precipitation",
                     "daily rain", "daily rainfall", "daily precipitation",
                     "daily_rain", "daily_rainfall", "daily_precip",
                     "daily_precipitation", "precipitation_sum",
                     "rain_sum", "prcp" -> "PRCP";

                // Snowfall
                case "snow", "snowfall", "daily snowfall",
                     "daily_snowfall", "snowfall_sum" -> "SNOW";

                // Snow Depth
                case "snow depth", "snow_depth", "daily snow depth",
                     "daily_snow_depth", "snwd", "aj1" -> "SNWD";

                // Average Wind Speed
                case "wind", "wind speed", "wind_speed",
                     "wind_speed_10m", "10m_wind_speed",
                     "daily_wind_speed", "daily_average_wind_speed",
                     "wnd", "awnd" -> "AWND";

                // Fastest Two-Minute Wind Speed
                case "fastest_2min_wind_speed", "wsf2" -> "WSF2";

                // Fastest Five-Second Wind Speed
                case "gust", "gusts", "wind gust", "wind_gust",
                     "wind_gusts", "wind_gusts_10m",
                     "fastest_5sec_wind_speed", "daily_max_wind_gust",
                     "wind_gusts_10m_max", "oc1", "wsf5" -> "WSF5";

                // Multiday Precipitation
                case "multiday_precipitation", "mdpr" -> "MDPR";

                // Number of Days in Multiday Precipitation
                case "multiday_precipitation_days", "dapr" -> "DAPR";

                default -> throw new UnsupportedDataType(
                        "Invalid daily field name for NOAA: " + field
                );
            };
        }

        return switch (normalizedField) {

            // Temperature
            case "temperature", "temp", "air_temperature",
                 "t2m", "temperature_2m", "2m_temperature",
                 "tmp" -> "TMP";

            // Dew Point
            case "dew point", "dewpoint", "dew_point",
                 "dew_point_2m", "dew_point_temperature",
                 "dew" -> "DEW";

            // Sea-Level Pressure
            case "sea level pressure", "sea_level_pressure",
                 "slp" -> "SLP";

            // Station Pressure
            case "station pressure", "station_pressure",
                 "stp", "ma1" -> "MA1";

            // Visibility
            case "visibility", "vis" -> "VIS";

            // Wind Speed and Direction
            case "wind", "wind speed", "wind_speed",
                 "wind_speed_10m", "10m_wind_speed",
                 "wind direction", "wind_dir", "wind_direction",
                 "wind_direction_10m", "wnd" -> "WND";

            // Wind Gusts
            case "gust", "wind gust", "gusts", "wind_gust",
                 "wind_gusts", "wind_gusts_10m", "oc1" -> "OC1";

            // Ceiling Height
            case "cloud ceiling", "ceiling height",
                 "cloud_ceiling", "clg", "cig" -> "CIG";

            // Cloud Cover
            case "sky cover", "cloud cover", "sky_cover",
                 "cloud_cover", "ga1" -> "GA1";

            // Precipitation
            case "rain", "rainfall", "precip", "precipitation",
                 "hourly_rain", "hourly_rainfall", "hourly_precip",
                 "hourly_precipitation", "precipitation_1h",
                 "aa1" -> "AA1";

            case "aa2" -> "AA2";
            case "aa3" -> "AA3";
            case "aa4" -> "AA4";

            // Snow Depth
            case "snow depth", "snow_depth",
                 "hourly_snow_depth", "aj1" -> "AJ1";

            // Snowfall Accumulation
            case "snow", "snowfall", "hourly_snowfall",
                 "snow_accumulation", "al1" -> "AL1";

            case "al2" -> "AL2";
            case "al3" -> "AL3";
            case "al4" -> "AL4";

            // Soil Temperature
            case "soil temperature", "soil_temperature",
                 "soil_temp", "st1" -> "ST1";

            default -> throw new UnsupportedDataType(
                    "Invalid hourly field name for NOAA: " + field
            );
        };
    }
    public static String getNOAADataset(String field, boolean daily) {
        String dataType = toNOAADatatype(field, daily);

        if (dataType == null) {
            return null;
        }

        return switch (dataType) {
            case "PRCP", "SNOW", "SNWD",
                 "TMAX", "TMIN", "TAVG",
                 "AWND", "WSF2", "WSF5",
                 "MDPR", "DAPR" -> "daily-summaries";

            default -> "global-hourly";
        };
    }


    /**
    converts a string of commonly used data types to open meteo data type.

     */
    public static String toOpenMeteoDatatype(String field) {

        if (field == null) {
            return null;
        }

        return switch (field.trim().toLowerCase(Locale.ROOT)) {

            // Air temperature
            case "tmp", "temp", "temperature",
                 "temperature_2m", "2m_temperature",
                 "air_temperature", "t2m"
                    -> "temperature_2m";

            // Daily maximum temperature
            case "tmax", "daily_max_temperature",
                 "max_temperature", "temperature_2m_max"
                    -> "temperature_2m_max";

            // Daily minimum temperature
            case "tmin", "daily_min_temperature",
                 "min_temperature", "temperature_2m_min"
                    -> "temperature_2m_min";

            // Daily average temperature
            case "tavg", "daily_avg_temperature",
                 "daily_average_temperature",
                 "temperature_2m_mean"
                    -> "temperature_2m_mean";

            // Dew point
            case "dew", "dew point", "dewpoint",
                 "dew_point", "dew_point_temperature",
                 "dew_point_2m", "dewpoint_2m"
                    -> "dew_point_2m";

            // Apparent temperature
            case "apparent temperature",
                 "apparent_temperature", "feels_like"
                    -> "apparent_temperature";

            // Precipitation
            case "precip", "prcp", "precipitation",
                 "p01i", "p06i",
                 "aa1", "aa2", "aa3", "aa4",
                 "rain_total", "hourly_precip",
                 "hourly_precipitation",
                 "daily_precipitation",
                 "daily_rainfall", "rainfall",
                 "precipitation_sum"
                    -> "precipitation";

            // Rain
            case "rain", "rain_sum", "daily_rain"
                    -> "rain";

            // Snowfall
            case "snow", "snowfall",
                 "al1", "al2", "al3", "al4",
                 "hourly_snowfall", "daily_snowfall",
                 "snowfall_sum", "snow_accumulation"
                    -> "snowfall";

            // Snow depth
            case "snwd", "aj1",
                 "snow depth", "snow_depth",
                 "sn1", "sn2",
                 "hourly_snow_depth", "daily_snow_depth"
                    -> "snow_depth";

            // Multi-day precipitation
            case "mdpr", "multiday_precipitation"
                    -> "multiday_precipitation";

            // Number of days in multi-day precipitation
            case "dapr", "multiday_precipitation_days"
                    -> "multiday_precipitation_days";

            // Weather conditions
            case "weather", "weather_code", "weathercode"
                    -> "weather_code";

            // Sea-level pressure
            case "mslp", "slp",
                 "sea level pressure", "sea_level_pressure",
                 "pressure_msl"
                    -> "pressure_msl";

            // Surface pressure
            case "stp", "ma1", "station pressure",
                 "surface pressure", "surface_pressure"
                    -> "surface_pressure";

            // Visibility
            case "vis", "visibility"
                    -> "visibility";

            // Cloud ceiling
            case "cig", "cloud_ceiling", "ceiling_height"
                    -> "cloud_ceiling";

            // Total cloud cover
            case "sky cover", "cloud cover",
                 "cloud_cover", "skc", "gf1"
                    -> "cloud_cover";

            // Cloud layers
            case "ga1", "ga2", "ga3",
                 "ga4", "ga5", "ga6"
                    -> "cloud_layer";

            // Low cloud cover
            case "cloud cover low", "cloud_cover_low"
                    -> "cloud_cover_low";

            // Middle cloud cover
            case "cloud cover mid", "cloud_cover_mid"
                    -> "cloud_cover_mid";

            // High cloud cover
            case "cloud cover high", "cloud_cover_high"
                    -> "cloud_cover_high";

            // Evapotranspiration
            case "et0", "et0_fao",
                 "et0_fao_evapotranspiration",
                 "evapotranspiration"
                    -> "et0_fao_evapotranspiration";

            // Vapour pressure deficit
            case "vapour pressure deficit",
                 "vapour_pressure_deficit", "vpd"
                    -> "vapour_pressure_deficit";

            // Wind speed
            case "wind", "wind speed", "wind_speed",
                 "wind_speed_10m", "10m wind",
                 "wds", "wnd"
                    -> "wind_speed_10m";

            // Daily average wind speed
            case "awnd", "daily_wind_speed",
                 "daily_average_wind_speed",
                 "wind_speed_10m_mean"
                    -> "wind_speed_10m_mean";

            // Fastest two-minute wind speed
            case "wsf2", "fastest_2min_wind_speed"
                    -> "fastest_2min_wind_speed";

            // Fastest five-second wind speed
            case "wsf5", "fastest_5sec_wind_speed",
                 "daily_max_wind_gust",
                 "wind_gusts_10m_max"
                    -> "wind_gusts_10m_max";

            // Wind speed at 100 meters
            case "wind_speed_100m", "100m wind"
                    -> "wind_speed_100m";

            // Wind direction
            case "wind direction", "wind_dir",
                 "wind_direction", "wind_direction_10m",
                 "wdf"
                    -> "wind_direction_10m";

            // Wind direction at 100 meters
            case "wind_direction_100m"
                    -> "wind_direction_100m";

            // Wind gusts
            case "gust", "wind gust", "wind_gust",
                 "wind_gusts", "wind_gusts_10m",
                 "gus", "oc1"
                    -> "wind_gusts_10m";

            // Soil temperature - unspecified depth
            case "st1", "soil_temperature"
                    -> "soil_temperature";

            // Soil temperature by depth
            case "soiltemp0to7",
                 "soil_temperature_0_to_7cm"
                    -> "soil_temperature_0_to_7cm";

            case "soiltemp7to28",
                 "soil_temperature_7_to_28cm"
                    -> "soil_temperature_7_to_28cm";

            case "soiltemp28to100",
                 "soil_temperature_28_to_100cm"
                    -> "soil_temperature_28_to_100cm";

            case "soiltemp100to255",
                 "soil_temperature_100_to_255cm"
                    -> "soil_temperature_100_to_255cm";

            // Soil moisture by depth
            case "soilmoist0to7",
                 "soil_moisture_0_to_7cm"
                    -> "soil_moisture_0_to_7cm";

            case "soilmoist7to28",
                 "soil_moisture_7_to_28cm"
                    -> "soil_moisture_7_to_28cm";

            case "soilmoist28to100",
                 "soil_moisture_28_to_100cm"
                    -> "soil_moisture_28_to_100cm";

            case "soilmoist100to255",
                 "soil_moisture_100_to_255cm"
                    -> "soil_moisture_100_to_255cm";

            // Relative humidity
            case "humidity", "relative_humidity",
                 "relative humidity", "rh2m",
                 "relative_humidity_2m", "humidity_2m"
                    -> "relative_humidity_2m";

            default -> throw new UnsupportedDataType(
                    "Invalid field name for Open-Meteo: " + field
            );
        };
    }
public static String extractValuesForSoil(String fieldName) {
        return switch (fieldName) {
            case "soil_moisture_0_to_7cm", "soil_temperature_0_to_7cm" -> "0 to 7 cm";
            case "soil_temperature_7_to_28cm", "soil_moisture_7_to_28cm" -> "7 to 28 cm";
            case "soil_moisture_28_to_100cm", "soil_temperature_28_to_100cm" -> "28 to 100 cm";
            case "soil_moisture_100_to_255cm", "soil_temperature_100_to_255cm" -> "100 to 255 cm";
            default -> "Not Soil";
        };
    }
}