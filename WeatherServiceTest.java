package com.example.weatherapp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WeatherServiceTest {

    @Test
    void describesClearSky() {
        assertEquals("Clear sky", WeatherService.describeWeatherCode(0));
    }

    @Test
    void describesThunderstorm() {
        assertEquals("Thunderstorm", WeatherService.describeWeatherCode(95));
        assertEquals("Thunderstorm with hail", WeatherService.describeWeatherCode(99));
    }

    @Test
    void describesUnknownWeatherCodes() {
        assertEquals("Unknown conditions (code 123)", WeatherService.describeWeatherCode(123));
    }
}
