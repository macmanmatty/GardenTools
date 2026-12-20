package com.example.FruitTrees.NOAA;

import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.OpenMeteo.LocationResponse;
import com.example.FruitTrees.Utilities.DataUtilities;
import com.example.FruitTrees.WeatherProcessor.DataFrequency;

import java.time.LocalDateTime;
import java.util.*;

public class NOAALocationResponse implements LocationResponse {

    private NOAADataMap hourlyDataMap = new NOAADataMap();

    private NOAADataMap dailyDataMap = new NOAADataMap();

    private List<NOAAWeatherRecord> noaaWeatherRecordList =
            new ArrayList<>();

    private Map<String, DataFrequency> dataFrequency = new HashMap<>();

    private Location location;

    private static final String DATA_SOURCE = "NOAA";

    @Override
    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public NOAADataMap getNoaaHourlyDataMap() {
        return hourlyDataMap;
    }

    public void setNoaaHourlyDataMap(NOAADataMap hourlyDataMap) {
        this.hourlyDataMap = hourlyDataMap;
    }

    public NOAADataMap getNoaaDailyDataMap() {
        return dailyDataMap;
    }

    public void setNoaaDailyDataMap(NOAADataMap dailyDataMap) {
        this.dailyDataMap = dailyDataMap;
    }

    @Override
    public LocalDateTime[] getTime() {
        return getNormalizedTime(hourlyDataMap);
    }
    @Override
    public LocalDateTime[] getDailyTime() {
        return getNormalizedTime(dailyDataMap);
    }

    @Override
    public Map<String, double[]> getData() {
        return convertData(hourlyDataMap);
    }

    public Map<String, DataFrequency > getDataFrequency() {
        return dataFrequency;
    }
    @Override
    public Map<String, double[]> getDailyData() {
        return convertData(dailyDataMap);
    }

    private LocalDateTime[] getNormalizedTime(NOAADataMap dataMap) {

        if (dataMap == null ||
                dataMap.getNormalizedTime() == null) {

            return new LocalDateTime[0];
        }

        return dataMap.getNormalizedTime();
    }

    private Map<String, double[]> convertData(NOAADataMap dataMap) {

        Map<String, double[]> result = new LinkedHashMap<>();

        if (dataMap == null ||
                dataMap.getNormalizedData() == null) {

            return result;
        }

        for (Map.Entry<String, double[]> entry :
                dataMap.getNormalizedData().entrySet()) {

            String openMeteoType =
                    DataUtilities.toOpenMeteoDatatype(
                            entry.getKey().toLowerCase(Locale.ROOT)
                    );

            result.put(openMeteoType, entry.getValue());
        }

        return result;
    }

    @Override
    public String getDataSource() {
        return DATA_SOURCE;
    }

    public List<NOAAWeatherRecord> getNoaaWeatherRecordList() {
        return noaaWeatherRecordList;
    }

    public void setNoaaWeatherRecordList(
            List<NOAAWeatherRecord> noaaWeatherRecordList) {

        this.noaaWeatherRecordList = noaaWeatherRecordList;
    }
}