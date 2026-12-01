package com.example.weatherapp;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class WeatherService {

    private final RestClient restClient;

    public WeatherService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public WeatherResponse getWeather(String city) {
        if (city == null || city.isBlank()) {
            throw new InvalidCityException("Enter a city name.");
        }
        if (city.length() > 100) {
            throw new InvalidCityException("City name must be 100 characters or fewer.");
        }

        try {
            GeocodingResponse geocoding = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("geocoding-api.open-meteo.com")
                            .path("/v1/search")
                            .queryParam("name", city.trim())
                            .queryParam("count", 1)
                            .queryParam("language", "en")
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(GeocodingResponse.class);

            if (geocoding == null || geocoding.results() == null || geocoding.results().isEmpty()) {
                throw new CityNotFoundException(city.trim());
            }

            Location location = geocoding.results().get(0);
            ForecastResponse forecast = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("api.open-meteo.com")
                            .path("/v1/forecast")
                            .queryParam("latitude", location.latitude())
                            .queryParam("longitude", location.longitude())
                            .queryParam("current", "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m")
                            .queryParam("daily", "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset")
                            .queryParam("timezone", "auto")
                            .queryParam("forecast_days", 5)
                            .build())
                    .retrieve()
                    .body(ForecastResponse.class);

            if (forecast == null || forecast.current() == null || forecast.daily() == null) {
                throw new WeatherApiException("The weather provider returned incomplete weather data.");
            }

            return toWeatherResponse(location, forecast);
        } catch (RestClientException exception) {
            throw new WeatherApiException("The live weather service could not be reached. Please try again later.", exception);
        }
    }

    private WeatherResponse toWeatherResponse(Location location, ForecastResponse forecast) {
        Current current = forecast.current();
        Daily daily = forecast.daily();
        int forecastCount = daily.time() == null ? 0 : daily.time().size();

        if (forecastCount == 0
                || !hasValues(daily.weatherCode(), forecastCount)
                || !hasValues(daily.temperatureMax(), forecastCount)
                || !hasValues(daily.temperatureMin(), forecastCount)
                || !hasValues(daily.sunrise(), forecastCount)
                || !hasValues(daily.sunset(), forecastCount)) {
            throw new WeatherApiException("The weather provider returned incomplete forecast data.");
        }

        List<WeatherResponse.DailyForecast> forecasts = IntStream.range(0, forecastCount)
                .mapToObj(index -> new WeatherResponse.DailyForecast(
                        daily.time().get(index),
                        daily.temperatureMax().get(index),
                        daily.temperatureMin().get(index),
                        daily.weatherCode().get(index),
                        describeWeatherCode(daily.weatherCode().get(index)),
                        daily.sunrise().get(index),
                        daily.sunset().get(index)))
                .toList();

        return new WeatherResponse(
                new WeatherResponse.LocationInfo(location.name(), location.country(), location.timezone()),
                new WeatherResponse.CurrentWeather(
                        current.time(),
                        current.temperature(),
                        current.apparentTemperature(),
                        current.relativeHumidity(),
                        current.windSpeed(),
                        current.precipitation(),
                        current.isDay() == 1,
                        current.weatherCode(),
                        describeWeatherCode(current.weatherCode())),
                forecasts);
    }

    private boolean hasValues(List<?> values, int count) {
        return values != null && values.size() >= count && values.subList(0, count).stream().allMatch(value -> value != null);
    }

    static String describeWeatherCode(int code) {
        return switch (code) {
            case 0 -> "Clear sky";
            case 1 -> "Mainly clear";
            case 2 -> "Partly cloudy";
            case 3 -> "Overcast";
            case 45, 48 -> "Fog";
            case 51, 53, 55 -> "Drizzle";
            case 56, 57 -> "Freezing drizzle";
            case 61, 63, 65 -> "Rain";
            case 66, 67 -> "Freezing rain";
            case 71, 73, 75 -> "Snowfall";
            case 77 -> "Snow grains";
            case 80, 81, 82 -> "Rain showers";
            case 85, 86 -> "Snow showers";
            case 95 -> "Thunderstorm";
            case 96, 99 -> "Thunderstorm with hail";
            default -> String.format(Locale.ROOT, "Unknown conditions (code %d)", code);
        };
    }

    record GeocodingResponse(List<Location> results) {
    }

    record Location(String name, String country, double latitude, double longitude, String timezone) {
    }

    record ForecastResponse(Current current, Daily daily) {
    }

    record Current(
            String time,
            @JsonProperty("temperature_2m") double temperature,
            @JsonProperty("apparent_temperature") double apparentTemperature,
            @JsonProperty("relative_humidity_2m") int relativeHumidity,
            @JsonProperty("wind_speed_10m") double windSpeed,
            double precipitation,
            @JsonProperty("is_day") int isDay,
            @JsonProperty("weather_code") int weatherCode) {
    }

    record Daily(
            List<String> time,
            @JsonProperty("weather_code") List<Integer> weatherCode,
            @JsonProperty("temperature_2m_max") List<Double> temperatureMax,
            @JsonProperty("temperature_2m_min") List<Double> temperatureMin,
            List<String> sunrise,
            List<String> sunset) {
    }
}
