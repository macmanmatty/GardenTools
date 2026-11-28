package com.example.FruitTrees.WeatherProcessor.BetweenDates;

import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.BetweenDates.TotalCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TotalCalculatorHourlyTest {

    private TotalCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new TotalCalculator();
        calculator.setDaily(false);
        calculator.before();
    }

    private void setWindow(
            int startDay,
            int startMonth,
            int endDay,
            int endMonth) {

        calculator.setStartMonthDay( startMonth, startDay);
        calculator.setEndMonthDay( endMonth, endDay);
    }

    /**
     * Generates hourly observations between two inclusive dates.
     */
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

    @Test
    void testSingleDay() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(24.0),
                calculator.getYearlyDataValues()

        );
    }

    @Test
    void testCompleteMonth() {

        setWindow(1, 6, 30, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 30, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(720.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testCompleteNonLeapYear() {

        setWindow(1, 1, 31, 12);

        processHours(
                LocalDateTime.of(2023, 1, 1, 0, 0),
                LocalDateTime.of(2023, 12, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(8760.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testCompleteLeapYear() {

        setWindow(1, 1, 31, 12);

        processHours(
                LocalDateTime.of(2024, 1, 1, 0, 0),
                LocalDateTime.of(2024, 12, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(8784.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testMultipleYears() {

        setWindow(1, 1, 31, 12);

        processHours(
                LocalDateTime.of(2023, 1, 1, 0, 0),
                LocalDateTime.of(2024, 12, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(8760.0, 8784.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testSeasonCrossingCalendarYear() {

        setWindow(1, 11, 31, 3);

        processHours(
                LocalDateTime.of(2023, 11, 1, 0, 0),
                LocalDateTime.of(2024, 3, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(3648.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testMultipleSeasonsCrossingCalendarYears() {

        setWindow(1, 11, 31, 3);

        processHours(
                LocalDateTime.of(2022, 11, 1, 0, 0),
                LocalDateTime.of(2024, 3, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(3624.0, 3648.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testObservationsOutsideWindowIgnored() {

        setWindow(1, 6, 30, 6);

        processHours(
                LocalDateTime.of(2024, 5, 1, 0, 0),
                LocalDateTime.of(2024, 7, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(720.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testDatasetStartsInMiddleOfSeason() {

        setWindow(1, 6, 30, 6);

        processHours(
                LocalDateTime.of(2024, 6, 15, 0, 0),
                LocalDateTime.of(2024, 6, 30, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(384.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testDatasetEndsInMiddleOfSeason() {

        setWindow(1, 6, 30, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 15, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(360.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testDatasetStartsInMiddleOfDay() {

        setWindow(1, 6, 30, 6);

        processHours(
                LocalDateTime.of(2024, 6, 15, 12, 0),
                LocalDateTime.of(2024, 6, 15, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(12.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testPartialSeasonCrossingCalendarYear() {

        setWindow(1, 11, 31, 3);

        processHours(
                LocalDateTime.of(2024, 1, 1, 0, 0),
                LocalDateTime.of(2024, 3, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(2184.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testMissingObservations() {

        setWindow(1, 6, 1, 6);

        LocalDateTime start =
                LocalDateTime.of(2024, 6, 1, 0, 0);

        for (int hour = 0; hour < 24; hour++) {

            double value = hour == 5 || hour == 10
                    ? Double.NaN
                    : 1.0;

            calculator.processWeather(
                    value,
                    start.plusHours(hour)
            );
        }

        calculator.after();

        assertEquals(
                List.of(22.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testMissingStartAndEndObservations() {

        setWindow(1, 6, 1, 6);

        LocalDateTime start =
                LocalDateTime.of(2024, 6, 1, 0, 0);

        for (int hour = 0; hour < 24; hour++) {

            double value = hour == 0 || hour == 23
                    ? Double.NaN
                    : 1.0;

            calculator.processWeather(
                    value,
                    start.plusHours(hour)
            );
        }

        calculator.after();

        assertEquals(
                List.of(22.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testInfiniteObservationsIgnored() {

        setWindow(1, 6, 1, 6);

        LocalDateTime start =
                LocalDateTime.of(2024, 6, 1, 0, 0);

        calculator.processWeather(
                Double.POSITIVE_INFINITY,
                start
        );

        calculator.processWeather(
                Double.NEGATIVE_INFINITY,
                start.plusHours(1)
        );

        calculator.processWeather(
                10.0,
                start.plusHours(2)
        );

        calculator.after();

        assertEquals(
                List.of(10.0),
                calculator.getYearlyDataValues()
        );
    }

    @Test
    void testFractionalValues() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                0.1
        );

        calculator.after();

        assertEquals(1, calculator.getYearlyDataValues().size());

        assertEquals(
                2.4,
                calculator.getYearlyDataValues().get(0),
                0.000001
        );
    }

    @Test
    void testNegativeValues() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                -5.0
        );

        calculator.after();

        assertEquals(
                List.of(-120.0),
                calculator.getYearlyDataValues()

        );
    }

    @Test
    void testZeroValues() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                0.0
        );

        calculator.after();

        assertEquals(
                List.of(0.0),
                calculator.getYearlyDataValues()

        );
    }

    @Test
    void testEmptyDataset() {

        setWindow(1, 1, 31, 12);

        calculator.after();

        assertTrue(calculator.getYearlyDataValues().isEmpty());
    }

    @Test
    void testNoObservationsInsideWindow() {

        setWindow(1, 6, 30, 6);

        processHours(
                LocalDateTime.of(2024, 1, 1, 0, 0),
                LocalDateTime.of(2024, 5, 31, 23, 0),
                1.0
        );

        calculator.after();

        assertTrue(calculator.getYearlyDataValues().isEmpty());
    }

    @Test
    void testAfterDoesNotDuplicateResult() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                1.0
        );

        calculator.after();
        calculator.after();

        assertEquals(
                List.of(24.0),
                calculator.getYearlyDataValues()

        );
    }

    @Test
    void testProcessorReuse() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                1.0
        );

        calculator.after();

        assertEquals(
                List.of(24.0),
                calculator.getYearlyDataValues()
        );

        calculator.before();

        processHours(
                LocalDateTime.of(2025, 6, 1, 0, 0),
                LocalDateTime.of(2025, 6, 1, 23, 0),
                2.0
        );

        calculator.after();

        assertEquals(
                List.of(48.0),
                calculator.getYearlyDataValues()
        );
    }



    @Test
    void testAllObservationsMissing() {

        setWindow(1, 6, 1, 6);

        processHours(
                LocalDateTime.of(2024, 6, 1, 0, 0),
                LocalDateTime.of(2024, 6, 1, 23, 0),
                Double.NaN
        );

        calculator.after();

        assertEquals(1, calculator.getYearlyDataValues().size());
///  figure out what to do if all observations are missing
//        assertTrue(
//                Double.isNaN(calculator.getYearlyDataValues().get(0))
//        );
    }
}