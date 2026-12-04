package com.skywallpaper.backend.controller;

import com.skywallpaper.backend.model.Aircraft;
import com.skywallpaper.backend.service.AircraftCacheService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class AircraftController {

    private final AircraftCacheService aircraftCacheService;


    public AircraftController(
            AircraftCacheService aircraftCacheService
    ) {
        this.aircraftCacheService =
                aircraftCacheService;
    }


    @GetMapping("/aircraft")
    public List<Aircraft> getAircraft(

            @RequestParam double lat,

            @RequestParam double lon,

            @RequestParam(defaultValue = "50")
            double radius

    ) {

        return aircraftCacheService.getAircraft(
                lat,
                lon,
                radius
        );
    }
}