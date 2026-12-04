
package com.skywallpaper.backend.service;

import com.skywallpaper.backend.model.Aircraft;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AircraftCacheService {

    private final AircraftService aircraftService;
    private final AircraftDetailsService aircraftDetailsService;

    private List<Aircraft> cachedAircraft = List.of();

    private double latitude;
    private double longitude;
    private double radius;

    private long lastUpdated = 0;

    private static final long CACHE_DURATION = 10_000;

    public AircraftCacheService(
            AircraftService aircraftService,
            AircraftDetailsService aircraftDetailsService
    ) {
        this.aircraftService = aircraftService;
        this.aircraftDetailsService = aircraftDetailsService;
    }

    public synchronized List<Aircraft> getAircraft(
            double latitude,
            double longitude,
            double radius
    ) {

        long now = System.currentTimeMillis();

        boolean sameArea =
                Math.abs(this.latitude - latitude) < 0.0001
                &&
                Math.abs(this.longitude - longitude) < 0.0001
                &&
                Math.abs(this.radius - radius) < 0.0001;

        boolean cacheValid =
                sameArea
                &&
                lastUpdated > 0
                &&
                (now - lastUpdated) < CACHE_DURATION;

        if (cacheValid) {

            aircraftDetailsService.enrichAircraftList(cachedAircraft);

            return cachedAircraft;
        }

        List<Aircraft> aircraft =
                aircraftService.fetchAircraft(
                        latitude,
                        longitude,
                        radius
                );

        cachedAircraft = aircraft;

        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;

        lastUpdated = now;

        aircraftDetailsService.enrichAircraftList(cachedAircraft);

        return cachedAircraft;
    }
}
