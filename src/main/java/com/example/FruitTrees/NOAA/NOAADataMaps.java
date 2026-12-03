package com.example.FruitTrees.NOAA;

import java.util.ArrayList;
import java.util.List;

public class NOAADataMaps {

   private  NOAADataMap hourlyMap;
   private  NOAADataMap dailyMap;

    public NOAADataMap getHourlyMap() {
        return hourlyMap;
    }

    public void setHourlyMap(NOAADataMap hourlyMap) {
        this.hourlyMap = hourlyMap;
    }

    public NOAADataMap getDailyMap() {
        return dailyMap;
    }

    public void setDailyMap(NOAADataMap dailyMap) {
        this.dailyMap = dailyMap;
    }
}
