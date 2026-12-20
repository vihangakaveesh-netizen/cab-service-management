package com.cabservice.dto;

import com.cabservice.domain.Driver;

public record DriverResponse(
        Long id,
        String name,
        String vehicleType,
        String plateNumber,
        double latitude,
        double longitude,
        boolean available) {

    public static DriverResponse from(Driver d) {
        return new DriverResponse(d.getId(), d.getName(), d.getVehicleType().getDisplayName(),
                d.getPlateNumber(), d.getLatitude(), d.getLongitude(), d.isAvailable());
    }
}
