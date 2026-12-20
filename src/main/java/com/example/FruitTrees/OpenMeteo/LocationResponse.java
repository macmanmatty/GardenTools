package com.example.FruitTrees.OpenMeteo;

import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.WeatherProcessor.DataFrequency;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public interface LocationResponse {

   LocalDateTime[] getTime();

    LocalDateTime[] getDailyTime();

    Map<String, double[]> getData();
    Location getLocation();

    Map<String, double[]> getDailyData();

    String getDataSource();
    public Map<String, DataFrequency > getDataFrequency();
}
