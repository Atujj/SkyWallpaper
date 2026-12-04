
package com.skywallpaper.backend.service;

import com.skywallpaper.backend.model.Aircraft;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AircraftDetailsService {

    private final RestClient restClient;
    private final JsonMapper objectMapper;

    private final Map<String, CacheEntry<AircraftDetails>>
            aircraftCache = new ConcurrentHashMap<>();

    private final Map<String, CacheEntry<RouteDetails>>
            routeCache = new ConcurrentHashMap<>();

    private final Set<String> inProgress =
            ConcurrentHashMap.newKeySet();

    private static final long SUCCESS_CACHE =
            24 * 60 * 60 * 1000L;

    private static final long NOT_FOUND_CACHE =
            6 * 60 * 60 * 1000L;

    private static final long ERROR_CACHE =
            5 * 60 * 1000L;

    public AircraftDetailsService(JsonMapper objectMapper) {

        this.objectMapper = objectMapper;

        this.restClient = RestClient.builder()
                .baseUrl("https://hexdb.io/api/v2")
                .build();
    }

    public void enrichAircraftList(List<Aircraft> aircraftList) {

        for (Aircraft aircraft : aircraftList) {

            String hex = aircraft.getIcao24();

            if (hex != null && !hex.isBlank()) {

                hex = hex.trim().toUpperCase();

                applyAircraftDetails(aircraft, hex);
            }

            String callsign = aircraft.getCallsign();

            if (callsign != null && !callsign.isBlank()) {

                callsign = callsign.trim().toUpperCase();

                applyRouteDetails(aircraft, callsign);
            }
        }
    }

    private void applyAircraftDetails(
            Aircraft aircraft,
            String hex
    ) {

        CacheEntry<AircraftDetails> entry =
                aircraftCache.get(hex);

        if (entry != null && entry.expiresAt > System.currentTimeMillis()) {

            if (entry.value != null) {
                AircraftDetails details = entry.value;

                aircraft.setManufacturer(details.manufacturer);
                aircraft.setAircraftType(details.type);
                aircraft.setRegistration(details.registration);
                aircraft.setRegisteredOwner(details.registeredOwner);
                aircraft.setOperatorFlagCode(details.operatorFlagCode);
            }

            return;
        }

        requestAircraftDetails(hex);
    }

    private void applyRouteDetails(
            Aircraft aircraft,
            String callsign
    ) {

        CacheEntry<RouteDetails> entry =
                routeCache.get(callsign);

        if (entry != null && entry.expiresAt > System.currentTimeMillis()) {

            if (entry.value != null) {
                RouteDetails route = entry.value;

                aircraft.setDepartureAirport(route.departureAirport);
                aircraft.setDepartureCode(route.departureCode);
                aircraft.setArrivalAirport(route.arrivalAirport);
                aircraft.setArrivalCode(route.arrivalCode);
            }

            return;
        }

        requestRouteDetails(callsign);
    }

    private void requestAircraftDetails(String hex) {

        String key = "aircraft:" + hex;

        if (!inProgress.add(key)) {
            return;
        }

        CompletableFuture.runAsync(() -> {

            try {

                String response = restClient.get()
                        .uri("/aircraft/{hex}", hex)
                        .retrieve()
                        .body(String.class);

                if (response == null || response.isBlank()) {
                    cacheAircraft(hex, null, NOT_FOUND_CACHE);
                    return;
                }

                JsonNode node = objectMapper.readTree(response);

                AircraftDetails details = new AircraftDetails(
                        text(node, "manufacturer"),
                        text(node, "type"),
                        text(node, "registration"),
                        text(node, "registered_owner"),
                        text(node, "operator_flag_code")
                );

                cacheAircraft(hex, details, SUCCESS_CACHE);

            } catch (RestClientResponseException e) {

                if (e.getStatusCode().value() == 404) {
                    cacheAircraft(hex, null, NOT_FOUND_CACHE);
                } else {
                    cacheAircraft(hex, null, ERROR_CACHE);
                }

            } catch (Exception e) {

                System.err.println(
                        "Aircraft detail lookup failed for "
                                + hex + ": " + e.getMessage()
                );

                cacheAircraft(hex, null, ERROR_CACHE);

            } finally {

                inProgress.remove(key);
            }

        });
    }

    private void requestRouteDetails(String callsign) {

        String key = "route:" + callsign;

        if (!inProgress.add(key)) {
            return;
        }

        CompletableFuture.runAsync(() -> {

            try {

                String response = restClient.get()
                        .uri("/routes/{callsign}", callsign)
                        .retrieve()
                        .body(String.class);

                if (response == null || response.isBlank()) {
                    cacheRoute(callsign, null, NOT_FOUND_CACHE);
                    return;
                }

                JsonNode node = objectMapper.readTree(response);

                JsonNode origin = node.path("origin");
                JsonNode destination = node.path("destination");

                RouteDetails route = new RouteDetails(
                        text(origin, "name"),
                        text(origin, "iata"),
                        text(destination, "name"),
                        text(destination, "iata")
                );

                cacheRoute(callsign, route, SUCCESS_CACHE);

            } catch (RestClientResponseException e) {

                if (e.getStatusCode().value() == 404) {
                    cacheRoute(callsign, null, NOT_FOUND_CACHE);
                } else {
                    cacheRoute(callsign, null, ERROR_CACHE);
                }

            } catch (Exception e) {

                System.err.println(
                        "Route lookup failed for "
                                + callsign + ": " + e.getMessage()
                );

                cacheRoute(callsign, null, ERROR_CACHE);

            } finally {

                inProgress.remove(key);
            }

        });
    }

    private void cacheAircraft(
            String hex,
            AircraftDetails details,
            long duration
    ) {

        aircraftCache.put(
                hex,
                new CacheEntry<>(
                        details,
                        System.currentTimeMillis() + duration
                )
        );
    }

    private void cacheRoute(
            String callsign,
            RouteDetails route,
            long duration
    ) {

        routeCache.put(
                callsign,
                new CacheEntry<>(
                        route,
                        System.currentTimeMillis() + duration
                )
        );
    }

    private String text(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (value.isMissingNode() || value.isNull()) {
            return null;
        }

        String result = value.asText().trim();

        return result.isEmpty() ? null : result;
    }

    private static class CacheEntry<T> {

        private final T value;
        private final long expiresAt;

        private CacheEntry(T value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    private static class AircraftDetails {

        private final String manufacturer;
        private final String type;
        private final String registration;
        private final String registeredOwner;
        private final String operatorFlagCode;

        private AircraftDetails(
                String manufacturer,
                String type,
                String registration,
                String registeredOwner,
                String operatorFlagCode
        ) {
            this.manufacturer = manufacturer;
            this.type = type;
            this.registration = registration;
            this.registeredOwner = registeredOwner;
            this.operatorFlagCode = operatorFlagCode;
        }
    }

    private static class RouteDetails {

        private final String departureAirport;
        private final String departureCode;
        private final String arrivalAirport;
        private final String arrivalCode;

        private RouteDetails(
                String departureAirport,
                String departureCode,
                String arrivalAirport,
                String arrivalCode
        ) {
            this.departureAirport = departureAirport;
            this.departureCode = departureCode;
            this.arrivalAirport = arrivalAirport;
            this.arrivalCode = arrivalCode;
        }
    }
}
