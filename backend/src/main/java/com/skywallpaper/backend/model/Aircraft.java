
package com.skywallpaper.backend.model;

public class Aircraft {

    private String icao24;
    private String callsign;
    private String country;

    private double longitude;
    private double latitude;
    private Double altitude;

    private boolean onGround;

    private Double speed;
    private Double heading;

    // Aircraft details
    private String manufacturer;
    private String aircraftType;
    private String registration;
    private String registeredOwner;
    private String operatorFlagCode;

    // Flight route
    private String departureAirport;
    private String departureCode;
    private String arrivalAirport;
    private String arrivalCode;

    public Aircraft() {
    }

    public Aircraft(
            String icao24,
            String callsign,
            String country,
            double longitude,
            double latitude,
            Double altitude,
            boolean onGround,
            Double speed,
            Double heading
    ) {
        this.icao24 = icao24;
        this.callsign = callsign;
        this.country = country;
        this.longitude = longitude;
        this.latitude = latitude;
        this.altitude = altitude;
        this.onGround = onGround;
        this.speed = speed;
        this.heading = heading;
    }

    public String getIcao24() { return icao24; }
    public void setIcao24(String icao24) { this.icao24 = icao24; }

    public String getCallsign() { return callsign; }
    public void setCallsign(String callsign) { this.callsign = callsign; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public Double getAltitude() { return altitude; }
    public void setAltitude(Double altitude) { this.altitude = altitude; }

    public boolean isOnGround() { return onGround; }
    public void setOnGround(boolean onGround) { this.onGround = onGround; }

    public Double getSpeed() { return speed; }
    public void setSpeed(Double speed) { this.speed = speed; }

    public Double getHeading() { return heading; }
    public void setHeading(Double heading) { this.heading = heading; }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }

    public String getAircraftType() { return aircraftType; }
    public void setAircraftType(String aircraftType) { this.aircraftType = aircraftType; }

    public String getRegistration() { return registration; }
    public void setRegistration(String registration) { this.registration = registration; }

    public String getRegisteredOwner() { return registeredOwner; }
    public void setRegisteredOwner(String registeredOwner) { this.registeredOwner = registeredOwner; }

    public String getOperatorFlagCode() { return operatorFlagCode; }
    public void setOperatorFlagCode(String operatorFlagCode) { this.operatorFlagCode = operatorFlagCode; }

    public String getDepartureAirport() { return departureAirport; }
    public void setDepartureAirport(String departureAirport) { this.departureAirport = departureAirport; }

    public String getDepartureCode() { return departureCode; }
    public void setDepartureCode(String departureCode) { this.departureCode = departureCode; }

    public String getArrivalAirport() { return arrivalAirport; }
    public void setArrivalAirport(String arrivalAirport) { this.arrivalAirport = arrivalAirport; }

    public String getArrivalCode() { return arrivalCode; }
    public void setArrivalCode(String arrivalCode) { this.arrivalCode = arrivalCode; }
}
