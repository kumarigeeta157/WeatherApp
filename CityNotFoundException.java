package com.example.weatherapp;

public class CityNotFoundException extends RuntimeException {

    public CityNotFoundException(String city) {
        super("No location found for \"" + city + "\".");
    }
}
