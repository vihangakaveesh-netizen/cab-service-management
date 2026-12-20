package com.cabservice.service;

import com.cabservice.domain.Driver;
import com.cabservice.domain.VehicleType;
import com.cabservice.repository.DriverRepository;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Nearest-driver dispatch using Haversine distance from the pickup point. */
@Service
public class DispatchService {

    private final DriverRepository drivers;

    public DispatchService(DriverRepository drivers) {
        this.drivers = drivers;
    }

    public Optional<Driver> findNearestAvailable(VehicleType type, double pickupLat, double pickupLng) {
        return nearest(drivers.findByAvailableTrueAndVehicleType(type), pickupLat, pickupLng);
    }

    public static Optional<Driver> nearest(Collection<Driver> candidates, double lat, double lng) {
        return candidates.stream()
                .filter(Driver::isAvailable)
                .min(Comparator.comparingDouble(
                        d -> GeoUtils.haversineKm(lat, lng, d.getLatitude(), d.getLongitude())));
    }
}
