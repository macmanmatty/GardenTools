package com.example.FruitTrees.NOAA;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class NOAADataMap {

    private Map<String, List<NOAAWeatherRecord>> noaaObservationsMap = new HashMap<>();


    private LocalDateTime[] normalizedTime;

    private Map<String, double[]> normalizedData=new HashMap<>();
    public void addRecords(List<NOAAWeatherRecord> records) {
   List <String> time = new ArrayList<>();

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

        noaaObservationsMap = records.stream()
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

    public Map<String, List<NOAAWeatherRecord>> getNoaaObservationsMap() {
        return noaaObservationsMap;
    }

    public void setNormalizedData(LocalDateTime[] normalizedTime, Map<String,double[]> normalizedData) {

    this.normalizedTime = normalizedTime;
    this.normalizedData = normalizedData;
        }

}
