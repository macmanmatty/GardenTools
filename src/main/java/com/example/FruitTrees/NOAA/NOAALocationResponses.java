package com.example.FruitTrees.NOAA;

import com.example.FruitTrees.Location.Location;
import com.example.FruitTrees.OpenMeteo.LocationResponse;
import com.example.FruitTrees.Utilities.DataUtilities;

import java.time.LocalDateTime;
import java.util.*;

public class NOAALocationResponses {

    List<NOAALocationResponse> noaaLocationResponses= new ArrayList<>();

    public List<NOAALocationResponse> getNoaaLocationResponses() {
        return noaaLocationResponses;
    }

    public void setNoaaLocationResponses(List<NOAALocationResponse> noaaLocationResponses) {
        this.noaaLocationResponses = noaaLocationResponses;
    }
}