package com.cabservice.repository;

import com.cabservice.domain.Driver;
import com.cabservice.domain.VehicleType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    List<Driver> findByAvailableTrueAndVehicleType(VehicleType vehicleType);

    List<Driver> findAllByOrderByIdAsc();
}
