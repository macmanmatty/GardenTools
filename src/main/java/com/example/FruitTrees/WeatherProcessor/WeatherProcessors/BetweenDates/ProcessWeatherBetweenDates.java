package com.example.FruitTrees.WeatherProcessor.WeatherProcessors.BetweenDates;

import com.example.FruitTrees.Utilities.ArrayUtilities;
import com.example.FruitTrees.Utilities.DataUtilities;
import com.example.FruitTrees.Utilities.DateUtilities;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.DateType;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.MonthlyAndDaily.DailyAndMonthlyWeatherProcessor;
import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.WeatherProcessor;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 *  base class for weather data processor that process data between dates yearly or semi-yearly weather between dates
 */
public abstract  class ProcessWeatherBetweenDates  extends WeatherProcessor {
    /**
     * the processed values for each year or semi year
     */
    protected List<Double>  yearlyDataValues=new ArrayList<>();

    /**
     *  this is true if  the weather falls between the given dates
     *  and the weather data is currently processing
     */
    private boolean processing;
    private YearMonth warningMonth;
    private  LocalDateTime currentDate;
    private boolean onEndDateCalled;
    private boolean firstObservation;

    public ProcessWeatherBetweenDates(String name) {
        super(name);
    }

    protected ProcessWeatherBetweenDates() {
    }
    @Override
    public void before() {
        super.before();
        yearlyDataValues.clear();

        processing = false;
        warningMonth = null;
        currentDate = null;
        onEndDateCalled = false;
        missedHours = 0;
        firstObservation=true;
    }
    /**
     * the overridden process data method that  processes 
     * weather data between dates
     * @param value the number value of the weather parameter
     * @param date the date and time the value happened
     */

    @Override
    public final void processWeather(double value, LocalDateTime date) {

        YearMonth observationMonth = YearMonth.from(date);
        currentDate = date;

        if (warningMonth != null
                && !warningMonth.equals(observationMonth)) {
            flushMissingHours();
        }

        warningMonth = observationMonth;

        DateType dateType = DateUtilities.checkDate(
                date, startDay, startMonth, endDay, endMonth, daily
        );

        // Start a new season at its normal boundary.
        if (dateType == DateType.START_PROCESSING) {
            processing = true;
            onStartDateLoop(date);
        }

        // If the dataset begins in the middle of a season,
        // initialize a partial season at the first observation.
        else if (firstObservation
                && isInsideProcessingWindow(date)) {

            processing = true;
            onStartDateLoop(date);
        }

        firstObservation = false;

        if (processing) {
            if (Double.isFinite(value)) {
                processWeatherBetween(value, date);
            } else {
                missedHours++;
            }
        }

        // Include the final observation before closing the season.
        if (dateType == DateType.END_PROCESSING && processing) {
            onEndDateLoop(date);
            processing = false;
        }
    }

    private boolean isInsideProcessingWindow(LocalDateTime date) {

        int month = date.getMonthValue();
        int day = date.getDayOfMonth();

        int current = month * 100 + day;
        int start = startMonth * 100 + startDay;
        int end = endMonth * 100 + endDay;

        if (start <= end) {
            return current >= start && current <= end;
        }

        // A season that crosses December 31.
        return current >= start || current <= end;
    }

    /**
     * method  for
     * preforming actions on weather start date
     * when the processing of weather starts
     * @param date  the current date and time of the weather  being processed
     * 
     */
    protected  void onStartDate(LocalDateTime date){}
    /**
     * method  for
     * preforming actions on weather start date
     * when the processing of weather starts
     * @param date  the current date and time of the weather  being processed
     *
     */
    protected  void onStartDateLoop(LocalDateTime date){
        onEndDateCalled=false;
        onStartDate(date);
    }
    /**
     *  method  for
     * preforming actions on weather end date
     * when the processing of weather ends
     * @param date  the current date and time of the weather  being processed
     */
    protected void onEndDate(LocalDateTime date){
    }
    /**
     *  method  for
     * preforming actions on weather end date
     * when the processing of weather ends
     * @param date  the current date and time of the weather  being processed
     */
    private void onEndDateLoop(LocalDateTime date){
        onEndDateCalled = true;
        onEndDate(date);
    }
    /**
     * subclass implemented method  for
     * processing the weather
     * @param date  the current date and time of the weather  being processed
     * @param  value the value of the weather data at the current date and time
     */
    protected abstract void processWeatherBetween(double value, LocalDateTime date);


    @Override
    public void calculateMeanAverageValue() {

        double average = yearlyDataValues.stream()
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .filter(Double::isFinite)
                .average()
                .orElse(Double.NaN);

        addAverageValue(
                "Mean Average For " + processorName + " " + average
        );
    }

    @Override
    public void calculateMedianAverageValue() {
        if (yearlyDataValues.isEmpty()) {
            addAverageValue("Median Average For " + processorName + " NaN");
            return;
        }

        double median = ArrayUtilities.medianOfList(yearlyDataValues);
        addAverageValue("Median Average For " + processorName + " " + median);
    }

    @Override
    public void after() {
        flushMissingHours();

        if (processing && currentDate != null && !onEndDateCalled) {
            onEndDateLoop(currentDate);
            processing = false;
        }
    }

    /**
     * stops all processing of data
     */
    @Override
    public void stopProcessing(){
        processing=false;
    }
    @Override
    public void startProcessing(){
        processing=true;
    }
    private void flushMissingHours() {
        if (warningMonth != null && missedHours > 0) {

            String unit = daily ? "days" : "hours";

            warnings.add(
                    "Incomplete Data Set of " + dataType
                            + ": missing " + missedHours
                            + " " + unit + " for " + warningMonth
                            + ". Calculations may not be accurate."
            );
        }

        missedHours = 0;
    }


}
    
