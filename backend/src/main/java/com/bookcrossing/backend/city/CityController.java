package com.bookcrossing.backend.city;

import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cities")
public class CityController {

    private final CityService cityService;

    public CityController(CityService cityService) {
        this.cityService = cityService;
    }

    @GetMapping
    public CitySearchResponse search(@RequestParam(required = false) String query) {
        List<String> cities = cityService.searchCities(query);
        Instant refreshedAt = cityService.getLastRefreshAt();
        return new CitySearchResponse(cities, refreshedAt);
    }

    public record CitySearchResponse(List<String> cities, Instant refreshedAt) {
    }
}
