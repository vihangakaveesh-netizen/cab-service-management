package com.cabservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cabservice.domain.Driver;
import com.cabservice.domain.VehicleType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DispatchServiceTest {

    private static final double PICKUP_LAT = 6.9271;
    private static final double PICKUP_LNG = 79.8612;

    @Test
    void picksNearestAvailableDriver() {
        Driver near = new Driver("Near", VehicleType.CAR, "A-1", 6.9300, 79.8500);
        Driver far = new Driver("Far", VehicleType.CAR, "A-2", 7.2906, 80.6337);

        Optional<Driver> result = DispatchService.nearest(List.of(far, near), PICKUP_LAT, PICKUP_LNG);

        assertTrue(result.isPresent());
        assertEquals("Near", result.get().getName());
    }

    @Test
    void skipsUnavailableDrivers() {
        Driver busyNear = new Driver("Busy", VehicleType.CAR, "B-1", 6.9300, 79.8500);
        busyNear.setAvailable(false);
        Driver farFree = new Driver("Free", VehicleType.CAR, "B-2", 7.2906, 80.6337);

        Optional<Driver> result = DispatchService.nearest(List.of(busyNear, farFree), PICKUP_LAT, PICKUP_LNG);

        assertEquals("Free", result.orElseThrow().getName());
    }

    @Test
    void returnsEmptyWhenNoDriversAvailable() {
        assertTrue(DispatchService.nearest(List.of(), PICKUP_LAT, PICKUP_LNG).isEmpty());
    }

    @Test
    void haversineMatchesKnownDistance() {
        // Colombo Fort to Kandy is roughly 96 km in a straight line.
        double km = GeoUtils.haversineKm(6.9344, 79.8428, 7.2906, 80.6337);
        assertTrue(km > 88 && km < 98, "unexpected distance: " + km);
        assertEquals(0.0, GeoUtils.haversineKm(6.9, 79.8, 6.9, 79.8), 1e-9);
    }
}
