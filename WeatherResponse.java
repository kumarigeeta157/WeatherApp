package com.example.weatherapp;

import java.util.List;

public record WeatherResponse(LocationInfo location, CurrentWeather current, List<DailyForecast> forecast) {

    public record LocationInfo(String name, String country, String timezone) {
    }

    public record CurrentWeather(
            String time,
            double temperature,
            double feelsLike,
            int humidity,
            double windSpeed,
            double precipitation,
            boolean isDay,
            int weatherCode,
            String condition) {
    }

    public record DailyForecast(
            String date,
            double temperatureMax,
            double temperatureMin,
            int weatherCode,
            String condition,
            String sunrise,
            String sunset) {
    }
}
