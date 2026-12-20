package com.example.FruitTrees.WeatherProcessor;

import com.example.FruitTrees.WeatherConroller.HourlyWeatherProcessRequest;
import com.example.FruitTrees.WeatherConroller.WeatherResponse.LocationWeatherResponse;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.WeatherProcessor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeatherProcessorFactoryTest {

    @Mock
    private ApplicationContext context;

    @Mock
    private WeatherProcessor processor;

    private WeatherProcessorFactory factory;

    private HourlyWeatherProcessRequest config;

    private LocationWeatherResponse response;

    @BeforeEach
    void setUp() {
        factory = new WeatherProcessorFactory(context);

        config = new HourlyWeatherProcessRequest();
        config.setProcessorName("HoursBetween");
        config.setHourlyDataType("temperature");

        response = new LocationWeatherResponse();
    }

    private void mockProcessor() {
        when(context.getBean(
                config.getProcessorName(),
                WeatherProcessor.class
        )).thenReturn(processor);
    }

    @Test
    void shouldReturnCorrectProcessor() {
        mockProcessor();

        WeatherProcessor result =
                factory.createProcessor(config, response);

        assertSame(processor, result);

        verify(context).getBean(
                "HoursBetween",
                WeatherProcessor.class
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "HoursBetween",
            "TotalMonthly",
            "Total"
    })
    void shouldRetrieveProcessorByName(String processorName) {
        config.setProcessorName(processorName);
        mockProcessor();

        WeatherProcessor result =
                factory.createProcessor(config, response);

        assertSame(processor, result);

        verify(context).getBean(
                processorName,
                WeatherProcessor.class
        );
    }

    @ParameterizedTest
    @CsvSource({
            "temperature, temperature_2m",
            "TMP, temperature_2m",
            "temperature_2m, temperature_2m",
            "dew point, dew_point_2m",
            "DEW, dew_point_2m",
            "dew_point_2m, dew_point_2m"
    })
    void shouldNormalizeDataType(
            String requestedType,
            String expectedType) {

        config.setHourlyDataType(requestedType);
        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setDataType(expectedType);
    }

    @Test
    void shouldConfigureStartAndEndDates() {
        config.setStartProcessMonth(11);
        config.setStartProcessDay(1);
        config.setEndProcessMonth(3);
        config.setEndProcessDay(31);

        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setStartMonthDay(11, 1);
        verify(processor).setEndMonthDay(3, 31);
    }

    @Test
    void shouldConfigureLocationWeatherResponse() {
        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setLocationWeatherResponse(
                same(response)
        );
    }

    @Test
    void shouldConfigureUpperAndLowerBounds() {
        config.setLowerBound(32);
        config.setUpperBound(45);

        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setLowerBound(32);
        verify(processor).setUpperBound(45);
    }

    @Test
    void shouldConfigureThreshold() {
        config.setThreshold(90);

        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setThreshold(90);
    }

    @ParameterizedTest
    @CsvSource({
            "true, true",
            "true, false",
            "false, true",
            "false, false"
    })
    void shouldConfigureAverageFlags(
            boolean mean,
            boolean median) {

        config.setCalculateMeanAverage(mean);
        config.setCalculateMedianAverage(median);

        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setCalculateMeanAverage(mean);
        verify(processor).setCalculateMedianAverage(median);
    }

    @ParameterizedTest
    @CsvSource({
            "true, true",
            "true, false",
            "false, true",
            "false, false"
    })
    void shouldConfigureMinAndMaxFlags(
            boolean min,
            boolean max) {

        config.setCalculateMin(min);
        config.setCalculateMax(max);

        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setCalculateMin(min);
        verify(processor).setCalculateMax(max);
    }

    @ParameterizedTest
    @CsvSource({
            "true,  true,  true,  true",
            "true,  true,  false, true",
            "true,  false, true,  true",
            "true,  false, false, false",
            "false, true,  true,  false",
            "false, true,  false, false",
            "false, false, true,  false",
            "false, false, false, false"
    })
    void shouldConfigureOnlyCalculateAverage(
            boolean onlyAverage,
            boolean mean,
            boolean median,
            boolean expected) {

        config.setOnlyCalculateAverage(onlyAverage);
        config.setCalculateMeanAverage(mean);
        config.setCalculateMedianAverage(median);

        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setOnlyCalculateAverage(expected);
    }

    @Test
    void shouldConfigureBins() {
        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setBins(config.getBins());
    }

    @Test
    void shouldConfigureDataTypes() {
        mockProcessor();

        factory.createProcessor(config, response);

        verify(processor).setDataTypes(config.getDataTypes());
    }

    @Test
    void shouldThrowExceptionForUnknownProcessor() {
        config.setProcessorName("NonexistentProcessor");

        when(context.getBean(
                "NonexistentProcessor",
                WeatherProcessor.class
        )).thenThrow(
                new NoSuchBeanDefinitionException(
                        "NonexistentProcessor"
                )
        );

        assertThrows(
                NoSuchBeanDefinitionException.class,
                () -> factory.createProcessor(config, response)
        );

        verifyNoInteractions(processor);
    }

    @Test
    void shouldConfigureEveryProcessorProperty() {
        config.setStartProcessMonth(11);
        config.setStartProcessDay(1);
        config.setEndProcessMonth(3);
        config.setEndProcessDay(31);

        config.setHourlyDataType("TMP");

        config.setCalculateMeanAverage(true);
        config.setCalculateMedianAverage(true);
        config.setOnlyCalculateAverage(true);
        config.setCalculateMin(true);
        config.setCalculateMax(true);

        config.setLowerBound(32);
        config.setUpperBound(45);
        config.setThreshold(40);

        mockProcessor();

        WeatherProcessor result =
                factory.createProcessor(config, response);

        assertSame(processor, result);

        verify(processor).setStartMonthDay(11, 1);
        verify(processor).setEndMonthDay(3, 31);
        verify(processor).setDataType("temperature_2m");
        verify(processor).setLocationWeatherResponse(response);
        verify(processor).setCalculateMeanAverage(true);
        verify(processor).setCalculateMedianAverage(true);
        verify(processor).setOnlyCalculateAverage(true);
        verify(processor).setCalculateMin(true);
        verify(processor).setCalculateMax(true);
        verify(processor).setUpperBound(45);
        verify(processor).setLowerBound(32);
        verify(processor).setThreshold(40);
        verify(processor).setBins(config.getBins());
        verify(processor).setDataTypes(config.getDataTypes());

        verifyNoMoreInteractions(processor);
    }

    @Test
    void shouldRetrieveNewProcessorForEachRequest() {
        WeatherProcessor secondProcessor =
                mock(WeatherProcessor.class);

        when(context.getBean(
                "HoursBetween",
                WeatherProcessor.class
        )).thenReturn(processor, secondProcessor);

        WeatherProcessor first =
                factory.createProcessor(config, response);

        WeatherProcessor second =
                factory.createProcessor(config, response);

        assertSame(processor, first);
        assertSame(secondProcessor, second);
        assertNotSame(first, second);

        verify(context, times(2)).getBean(
                "HoursBetween",
                WeatherProcessor.class
        );
    }
}