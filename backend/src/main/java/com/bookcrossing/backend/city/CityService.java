package com.bookcrossing.backend.city;

import com.bookcrossing.backend.common.SearchTextNormalizer;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class CityService {

    private final ObjectMapper objectMapper;
    private final ResourceLoader resourceLoader;
    private final HttpClient httpClient;
    private final String sourceUrl;
    private final String fallbackFile;
    private final AtomicReference<List<String>> citiesCache;
    private volatile Instant lastRefreshAt = Instant.EPOCH;

    public CityService(
        ObjectMapper objectMapper,
        ResourceLoader resourceLoader,
        @Value("${app.cities.source-url}") String sourceUrl,
        @Value("${app.cities.fallback-file}") String fallbackFile
    ) {
        this.objectMapper = objectMapper;
        this.resourceLoader = resourceLoader;
        this.sourceUrl = sourceUrl;
        this.fallbackFile = fallbackFile;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.citiesCache = new AtomicReference<>(List.of());
        initializeCache();
    }

    public List<String> searchCities(String query) {
        List<String> cities = getCities();
        if (query == null || query.isBlank()) {
            return cities.stream().limit(30).toList();
        }
        String normalized = SearchTextNormalizer.normalize(query);
        return cities.stream()
            .filter(city -> SearchTextNormalizer.normalize(city).contains(normalized))
            .limit(30)
            .toList();
    }

    public boolean isValidCity(String city) {
        String normalized = SearchTextNormalizer.normalize(city);
        return getCities().stream().anyMatch(item -> SearchTextNormalizer.normalize(item).equals(normalized));
    }

    @Scheduled(fixedDelay = 3600000)
    public void refreshCache() {
        try {
            List<String> refreshed = fetchCitiesFromApi();
            if (!refreshed.isEmpty()) {
                citiesCache.set(refreshed);
                lastRefreshAt = Instant.now();
            }
        } catch (Exception ignored) {
            // Keep previously cached values on fetch failure.
        }
    }

    public Instant getLastRefreshAt() {
        return lastRefreshAt;
    }

    private List<String> getCities() {
        List<String> cached = citiesCache.get();
        if (!cached.isEmpty()) {
            return cached;
        }
        initializeCache();
        return citiesCache.get();
    }

    private synchronized void initializeCache() {
        if (!citiesCache.get().isEmpty()) {
            return;
        }
        List<String> fetched = Collections.emptyList();
        try {
            fetched = fetchCitiesFromApi();
        } catch (Exception ignored) {
            // fallback below
        }
        if (fetched.isEmpty()) {
            fetched = loadFallbackCities();
        }
        citiesCache.set(fetched);
        lastRefreshAt = Instant.now();
    }

    private List<String> fetchCitiesFromApi() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(sourceUrl))
            .GET()
            .timeout(Duration.ofSeconds(7))
            .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            return List.of();
        }
        JsonNode root = objectMapper.readTree(response.body());
        Set<String> set = new LinkedHashSet<>();
        collectCities(root, set);
        List<String> result = new ArrayList<>(set);
        Collections.sort(result);
        return result;
    }

    private void collectCities(JsonNode node, Set<String> collector) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isObject()) {
            JsonNode areas = node.get("areas");
            if (areas != null && areas.isArray()) {
                if (areas.isEmpty()) {
                    JsonNode name = node.get("name");
                    if (name != null && !name.asText().isBlank()) {
                        collector.add(name.asText().trim());
                    }
                } else {
                    areas.forEach(item -> collectCities(item, collector));
                }
            }
        } else if (node.isArray()) {
            node.forEach(item -> collectCities(item, collector));
        }
    }

    private List<String> loadFallbackCities() {
        Resource resource = resourceLoader.getResource("classpath:" + fallbackFile);
        try (InputStream stream = resource.getInputStream()) {
            List<String> cities = objectMapper.readValue(stream, new TypeReference<>() {});
            return cities.stream().map(String::trim).filter(item -> !item.isBlank()).sorted().toList();
        } catch (IOException ex) {
            return List.of("Moscow", "Saint Petersburg");
        }
    }
}
