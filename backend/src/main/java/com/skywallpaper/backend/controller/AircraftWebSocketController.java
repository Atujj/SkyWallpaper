package com.skywallpaper.backend.controller;

import com.skywallpaper.backend.service.AircraftWebSocketService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
public class AircraftWebSocketController {

    private final AircraftWebSocketService
            aircraftWebSocketService;

    public AircraftWebSocketController(
            AircraftWebSocketService aircraftWebSocketService
    ) {
        this.aircraftWebSocketService =
                aircraftWebSocketService;
    }

    @MessageMapping("/aircraft")
    public void selectLocation(
            Map<String, Object> request
    ) {

        double lat =
                ((Number) request.get("lat"))
                        .doubleValue();

        double lon =
                ((Number) request.get("lon"))
                        .doubleValue();

        double radius =
                ((Number) request.get("radius"))
                        .doubleValue();

        aircraftWebSocketService.updateLocation(
                lat,
                lon,
                radius
        );

        aircraftWebSocketService
                .broadcastAircraftNow();
    }
}