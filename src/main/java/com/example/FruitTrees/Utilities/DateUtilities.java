package com.example.FruitTrees.Utilities;

import com.example.FruitTrees.WeatherProcessor.WeatherProcessors.DateType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class DateUtilities {

    private DateUtilities() {
    }

    /**
     * check if a YYYY-MM-DD date has a time if not adds the 00:00 time to it.

     * @param date the date to check
     * @return the YYYY-MM-DD  date with a time of 0 hours and 0 minutes
     */
    public static  String convertStringDateStringDateTime(String date){
        if(!date.contains("T") &&  !date.contains("t") ){
            date=date+"T00:00";
        }
        return date;
    }

    /**
     * checks to see if a date is between  the start
     * and end dates for processing weather
     * @param currentMonth numeric month value
     * @param currentDay  the numeric day value
     * @return true if the date is range false if not
     */
    boolean dateInRange( int startMonth, int endMonth, int startDay, int endDay, int currentMonth, int currentDay) {
        if (currentMonth > startMonth && currentMonth < endMonth) {
            return true;
        } else if (currentMonth == startMonth && currentMonth == endMonth) {
            // If the month is the same, check if the day is within the range
            return currentDay >= startDay && currentDay <= endDay;
        } else if (currentMonth == startMonth) {
            // If the month is the start month, check if the day is greater than or equal to the start day
            return currentDay >= startDay;
        } else if (currentMonth == endMonth) {
            // If the month is the end month, check if the day is less than or equal to the end day
            return currentDay <= endDay;
        } else {
            // If the month is neither the start nor end month, it's outside the range
            return false;
        }
    }

    public int findDate(List<String> openMeteoDateAndTime, String startDateTime){
        String localDateTimeStart=DateUtilities.convertStringDateStringDateTime(startDateTime);
        int size=openMeteoDateAndTime.size();
        for(int count=0; count<size; count++){
            if(openMeteoDateAndTime.equals(localDateTimeStart)){
                return count;
            }
        }
        throw new IllegalArgumentException("Date: "+ startDateTime+ "Is  Out Of Bounds");
    }



    /**
     * Determines whether an observation is at the start or end
     * of the processing window.
     *
     * Daily observations are represented at midnight.
     * Hourly observations end at 23:00 on the end date.
     */
    public static DateType checkDate(
            LocalDateTime localDate,
            int startDay,
            int startMonth,
            int endDay,
            int endMonth,
            boolean daily) {

        int dayOfMonth = localDate.getDayOfMonth();
        int month = localDate.getMonthValue();
        int hour = localDate.getHour();

        int endHour = daily ? 0 : 23;

        if (dayOfMonth == endDay
                && month == endMonth
                && hour == endHour) {

            return DateType.END_PROCESSING;
        }

        if (dayOfMonth == startDay
                && month == startMonth
                && hour == 0) {

            return DateType.START_PROCESSING;
        }

        return DateType.STANDARD_DAY;
    }


    /**
     * Classifies calendar boundaries independently of
     * weather processing start and end dates.
     */
    public static DateType checkCalendarDate(LocalDateTime date) {

        int day = date.getDayOfMonth();
        int month = date.getMonthValue();
        int hour = date.getHour();

        if (month == 12 && day == 31 && hour == 23) {
            return DateType.NEW_YEARS_EVE;
        }

        if (month == 1 && day == 1 && hour == 0) {
            return DateType.NEW_YEARS_DAY;
        }

        if (day == 1 && hour == 0) {
            return DateType.FIRST_DAY_OF_MONTH;
        }

        if (day == date.toLocalDate().lengthOfMonth()
                && hour == 23) {
            return DateType.LAST_DAY_OF_MONTH;
        }

        return DateType.NORMAL_HOUR;
    }


    public static Optional<LocalDateTime> calculateMeanAverageDate(List<Optional<LocalDateTime>> dateOptionals, float percentMissing) {
            List<LocalDateTime> dates = dateOptionals.stream()
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .collect(Collectors.toList());
            if(dateOptionals.size()-dates.size()>dateOptionals.size()*percentMissing){
                return Optional.empty();
            }

            if (dates.isEmpty()) return Optional.empty();

            long avgEpochSeconds = (long) dates.stream()
                    .mapToLong(date -> date.toEpochSecond(ZoneOffset.UTC))
                    .average()
                    .orElseThrow();

            return Optional.of(LocalDateTime.ofEpochSecond(avgEpochSeconds, 0, ZoneOffset.UTC));
        }


        public static Optional<LocalDateTime> calculateMedianAverageDate(List<Optional<LocalDateTime>> dateOptionals, float percentMissing) {
            List<LocalDateTime> dates = dateOptionals.stream()
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .collect(Collectors.toList());

            // Check if too many are missing
            if (dateOptionals.size() - dates.size() > dateOptionals.size() * percentMissing) {
                return Optional.empty();
            }

            if (dates.isEmpty()) return Optional.empty();

            // Convert to epoch seconds and sort
            List<Long> epochSeconds = dates.stream()
                    .map(date -> date.toEpochSecond(ZoneOffset.UTC))
                    .sorted()
                    .collect(Collectors.toList());

            int n = epochSeconds.size();
            long medianEpoch;

            if (n % 2 == 0) {
                medianEpoch = (epochSeconds.get(n / 2 - 1) + epochSeconds.get(n / 2)) / 2;
            } else {
                medianEpoch = epochSeconds.get(n / 2);
            }

            return Optional.of(LocalDateTime.ofEpochSecond(medianEpoch, 0, ZoneOffset.UTC));
        }





    /**
             * gets the year from a string date with or without a Time
             * @param date
             * @return
             */
    public  static int getYear(String date){
        if(date.contains("T") || date.contains("t")  ) {
            LocalDateTime localDateTime = LocalDateTime.parse(date);
           return localDateTime.getYear();
        }
        else{
            LocalDate localDate = LocalDate.parse(date);
            return localDate.getYear();
        }
   }





}
