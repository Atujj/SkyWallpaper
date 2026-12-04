package com.skywallpaper.backend.service;

import com.skywallpaper.backend.model.Aircraft;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AircraftWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;
    private final AircraftCacheService aircraftCacheService;

    private Double latitude;
    private Double longitude;
    private Double radius;

    public AircraftWebSocketService(
            SimpMessagingTemplate messagingTemplate,
            AircraftCacheService aircraftCacheService
    ) {
        this.messagingTemplate = messagingTemplate;
        this.aircraftCacheService = aircraftCacheService;
    }

    public synchronized void updateLocation(
            double latitude,
            double longitude,
            double radius
    ) {

        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;
    }

    public synchronized void broadcastAircraftNow() {

        if (
                latitude == null ||
                longitude == null ||
                radius == null
        ) {
            return;
        }

        List<Aircraft> aircraft =
                aircraftCacheService.getAircraft(
                        latitude,
                        longitude,
                        radius
                );

        messagingTemplate.convertAndSend(
                "/topic/aircraft",
                aircraft
        );
    }

    @Scheduled(fixedRate = 10000)
    public synchronized void broadcastAircraft() {

        broadcastAircraftNow();
    }
}