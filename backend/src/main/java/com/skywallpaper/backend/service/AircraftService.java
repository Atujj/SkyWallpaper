package com.skywallpaper.backend.service;

import com.skywallpaper.backend.model.Aircraft;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

@Service
public class AircraftService {

    private final RestClient restClient;
    private final JsonMapper objectMapper;


    public AircraftService(JsonMapper objectMapper) {

        this.restClient = RestClient.builder()
                .baseUrl("https://opensky-network.org/api")
                .build();

        this.objectMapper = objectMapper;
    }


    public List<Aircraft> fetchAircraft(
            double latitude,
            double longitude,
            double radius
    ) {

        try {

            // Convert radius to approximate latitude/longitude range
            double latitudeDelta =
                    radius / 111.0;

            double longitudeDelta =
                    radius /
                    (
                        111.0 *
                        Math.cos(
                            Math.toRadians(latitude)
                        )
                    );


            double lamin =
                    latitude - latitudeDelta;

            double lamax =
                    latitude + latitudeDelta;

            double lomin =
                    longitude - longitudeDelta;

            double lomax =
                    longitude + longitudeDelta;


            // Request aircraft from OpenSky
            String response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/states/all")
                            .queryParam("lamin", lamin)
                            .queryParam("lomin", lomin)
                            .queryParam("lamax", lamax)
                            .queryParam("lomax", lomax)
                            .build())
                    .retrieve()
                    .body(String.class);


            JsonNode root =
                    objectMapper.readTree(response);

            JsonNode states =
                    root.get("states");


            List<Aircraft> aircraftList =
                    new ArrayList<>();


            if (states == null || states.isNull()) {
                return aircraftList;
            }


            for (JsonNode state : states) {

                String icao24 =
                        getText(state, 0);

                String callsign =
                        getText(state, 1);

                String country =
                        getText(state, 2);

                Double aircraftLongitude =
                        getDouble(state, 5);

                Double aircraftLatitude =
                        getDouble(state, 6);

                Double altitude =
                        getDouble(state, 7);

                Boolean onGround =
                        getBoolean(state, 8);

                Double speed =
                        getDouble(state, 9);

                Double heading =
                        getDouble(state, 10);


                // Invalid coordinates
                if (
                        aircraftLatitude == null ||
                        aircraftLongitude == null
                ) {
                    continue;
                }


                // Ignore aircraft on the ground
                if (Boolean.TRUE.equals(onGround)) {
                    continue;
                }


                Aircraft aircraft =
                        new Aircraft(
                                icao24,
                                callsign,
                                country,
                                aircraftLongitude,
                                aircraftLatitude,
                                altitude,
                                false,
                                speed,
                                heading
                        );


                // Calculate actual distance
                // from selected location
                double distance =
                        calculateDistance(
                                latitude,
                                longitude,
                                aircraftLatitude,
                                aircraftLongitude
                        );


                // Only return aircraft
                // actually inside the radius
                if (distance <= radius) {

                    aircraftList.add(
                            aircraft
                    );
                }
            }


            return aircraftList;


        } catch (Exception e) {

            throw new RuntimeException(
                    "Failed to fetch aircraft data",
                    e
            );
        }
    }


    private String getText(
            JsonNode node,
            int index
    ) {

        JsonNode value =
                node.get(index);

        if (
                value == null ||
                value.isNull()
        ) {
            return null;
        }

        return value.asText().trim();
    }


    private Double getDouble(
            JsonNode node,
            int index
    ) {

        JsonNode value =
                node.get(index);

        if (
                value == null ||
                value.isNull()
        ) {
            return null;
        }

        return value.asDouble();
    }


    private Boolean getBoolean(
            JsonNode node,
            int index
    ) {

        JsonNode value =
                node.get(index);

        if (
                value == null ||
                value.isNull()
        ) {
            return null;
        }

        return value.asBoolean();
    }


    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2
    ) {

        final double earthRadius =
                6371.0;


        double dLat =
                Math.toRadians(
                        lat2 - lat1
                );

        double dLon =
                Math.toRadians(
                        lon2 - lon1
                );


        double a =
                Math.sin(dLat / 2) *
                Math.sin(dLat / 2)

                +

                Math.cos(
                        Math.toRadians(lat1)
                ) *
                Math.cos(
                        Math.toRadians(lat2)
                ) *
                Math.sin(dLon / 2) *
                Math.sin(dLon / 2);


        double c =
                2 * Math.atan2(
                        Math.sqrt(a),
                        Math.sqrt(1 - a)
                );


        return earthRadius * c;
    }
}