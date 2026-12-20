package com.cabservice.repository;

import com.cabservice.domain.AppUser;
import com.cabservice.domain.Booking;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerOrderByCreatedAtDesc(AppUser customer);

    List<Booking> findAllByOrderByCreatedAtDesc();
}
