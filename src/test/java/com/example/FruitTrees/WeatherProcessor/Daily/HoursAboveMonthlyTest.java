package com.example.FruitTrees.WeatherProcessor.Daily;

import com.example.FruitTrees.WeatherConroller.WeatherResponse.LocationWeatherResponse;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.MonthlyAndDaily.HoursAboveMonthly;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HoursAboveMonthlyTest {

    private HoursAboveMonthly calculator;

    @BeforeEach
    void setUp() {
        calculator = new HoursAboveMonthly();

        calculator.setDaily(false);
        calculator.setThreshold(90.0);
        calculator.setDataType("Temperature");
        calculator.setLocationWeatherResponse(
                new LocationWeatherResponse()
        );

        calculator.before();
    }
    private double getMonthlyResult(int year, String month) {

        String key = "Monthly Hours Of Temperature Above 90.0";

        String result = calculator.getLocationWeatherResponse()
                .getYearlyValues(String.valueOf(year))
                .getMonthlyValues(month)
                .getValues()
                .get(key);

        assertNotNull(result, "Missing monthly result for "
                + month + " " + year);

        return Double.parseDouble(result);
    }
    private void processHours(
            LocalDateTime start,
            LocalDateTime end,
            double value) {

        for (LocalDateTime date = start;
             !date.isAfter(end);
             date = date.plusHours(1)) {

            calculator.processWeather(value, date);
        }
    }

    private List<Double> getMonth(String month) {
        return calculator.getMonthlyValues().get(month);
    }
    @Test
    void testHoursEqualToThreshold() {

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 30, 23, 0),
                90.0
        );

        calculator.after();

        assertEquals(720.0, getMonthlyResult(2024, "JUNE"));
    }

    @Test
    void testAllHoursBelowThreshold() {

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 30, 23, 0),
                85.0
        );

        calculator.after();

        assertEquals(0.0, getMonthlyResult(2024, "JUNE"));
    }

    @Test
    void testMultipleMonths() {

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 8, 31, 23, 0),
                95.0
        );

        calculator.after();

        assertEquals(720.0, getMonthlyResult(2024, "JUNE"));
        assertEquals(744.0, getMonthlyResult(2024, "JULY"));
        assertEquals(744.0, getMonthlyResult(2024, "AUGUST"));
    }

    @Test
    void testMultipleYears() {

        processHours(
                LocalDateTime.of(2023, 1, 1, 0, 0),
                LocalDateTime.of(2024, 12, 31, 23, 0),
                95.0
        );

        calculator.after();

        assertEquals(672.0, getMonthlyResult(2023, "FEBRUARY"));
        assertEquals(696.0, getMonthlyResult(2024, "FEBRUARY"));

        assertEquals(720.0, getMonthlyResult(2023, "JUNE"));
        assertEquals(720.0, getMonthlyResult(2024, "JUNE"));

        assertEquals(744.0, getMonthlyResult(2023, "DECEMBER"));
        assertEquals(744.0, getMonthlyResult(2024, "DECEMBER"));
    }

    @Test
    void testAllObservationsMissing() {

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 30, 23, 0),
                Double.NaN
        );

        calculator.after();


    }
}