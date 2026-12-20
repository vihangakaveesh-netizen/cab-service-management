package com.cabservice.dto;

import com.cabservice.domain.Booking;
import com.cabservice.domain.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        Long id,
        BookingStatus status,
        String customerEmail,
        String customerName,
        String vehicleType,
        double pickupLat,
        double pickupLng,
        double dropoffLat,
        double dropoffLng,
        BigDecimal distanceKm,
        BigDecimal fareLkr,
        String currency,
        DriverResponse driver,
        Instant createdAt,
        Instant updatedAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(),
                b.getStatus(),
                b.getCustomer().getEmail(),
                b.getCustomer().getFullName(),
                b.getVehicleType().getDisplayName(),
                b.getPickupLat(),
                b.getPickupLng(),
                b.getDropoffLat(),
                b.getDropoffLng(),
                b.getDistanceKm(),
                b.getFareLkr(),
                "LKR",
                b.getDriver() == null ? null : DriverResponse.from(b.getDriver()),
                b.getCreatedAt(),
                b.getUpdatedAt());
    }
}
