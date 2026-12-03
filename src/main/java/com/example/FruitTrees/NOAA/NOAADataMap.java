package com.example.FruitTrees.NOAA;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class NOAADataMap {

    private Map<String, List<NOAAWeatherRecord>> noaaHourlyObservationsMap = new HashMap<>();

    private List <String> time = new ArrayList<>();

    private LocalDateTime[] normalizedTime;

    private Map<String, double[]> normalizedData=new HashMap<>();
    boolean daily = false;
    public void addRecords(List<NOAAWeatherRecord> records) {

        records.sort(
                Comparator.comparing(
                        NOAAWeatherRecord::getDate,
                        Comparator.nullsLast(Comparator.naturalOrder())
                )
        );

        time = records.stream()
                .map(NOAAWeatherRecord::getDate)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        noaaHourlyObservationsMap = records.stream()
                .filter(record -> record.getDatatype() != null)
                .collect(Collectors.groupingBy(
                        NOAAWeatherRecord::getDatatype
                ));
    }



    public LocalDateTime[] getNormalizedTime() {
        return normalizedTime;
    }

    public Map<String, double[]> getNormalizedData() {
        return normalizedData;
    }

    public Map<String, List<NOAAWeatherRecord>> getNoaaHourlyObservationsMap() {
        return noaaHourlyObservationsMap;
    }

    public void setNormalizedData(LocalDateTime[] normalizedTime, Map<String,double[]> normalizedData) {

    this.normalizedTime = normalizedTime;
    this.normalizedData = normalizedData;
        }

    public boolean isDaily() {
        return daily;
    }

    public void setDaily(boolean daily) {
        this.daily = daily;
    }
}
