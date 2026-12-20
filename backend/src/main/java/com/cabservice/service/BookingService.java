package com.cabservice.service;

import com.cabservice.domain.AppUser;
import com.cabservice.domain.Booking;
import com.cabservice.domain.BookingStatus;
import com.cabservice.domain.Driver;
import com.cabservice.domain.VehicleType;
import com.cabservice.dto.BookingRequest;
import com.cabservice.dto.BookingResponse;
import com.cabservice.dto.FareQuote;
import com.cabservice.repository.BookingRepository;
import com.cabservice.repository.DriverRepository;
import com.cabservice.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookings;
    private final UserRepository users;
    private final DriverRepository drivers;
    private final DispatchService dispatch;
    private final FareService fares;

    public BookingService(BookingRepository bookings, UserRepository users, DriverRepository drivers,
                          DispatchService dispatch, FareService fares) {
        this.bookings = bookings;
        this.users = users;
        this.drivers = drivers;
        this.dispatch = dispatch;
        this.fares = fares;
    }

    /** Creates a REQUESTED booking and immediately auto-assigns the nearest available driver if any. */
    @Transactional
    public BookingResponse create(String email, BookingRequest req) {
        AppUser customer = users.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        VehicleType type = VehicleType.parse(req.vehicleType());
        BigDecimal distance = BigDecimal.valueOf(GeoUtils.haversineKm(
                req.pickupLat(), req.pickupLng(), req.dropoffLat(), req.dropoffLng()))
                .setScale(2, RoundingMode.HALF_UP);
        FareQuote quote = fares.quote(type, distance, Boolean.TRUE.equals(req.peak()));

        Booking booking = new Booking(customer, type, req.pickupLat(), req.pickupLng(),
                req.dropoffLat(), req.dropoffLng(), distance, quote.totalFareLkr());
        dispatch.findNearestAvailable(type, req.pickupLat(), req.pickupLng())
                .ifPresent(driver -> assignDriver(booking, driver));
        return BookingResponse.from(bookings.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> list(String email, boolean staff) {
        List<Booking> result;
        if (staff) {
            result = bookings.findAllByOrderByCreatedAtDesc();
        } else {
            AppUser customer = users.findByEmail(email)
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user"));
            result = bookings.findByCustomerOrderByCreatedAtDesc(customer);
        }
        return result.stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse get(String email, boolean staff, Long id) {
        return BookingResponse.from(loadVisible(email, staff, id));
    }

    @Transactional
    public BookingResponse autoDispatch(Long id) {
        Booking booking = load(id);
        requireStatus(booking, BookingStatus.REQUESTED);
        Driver driver = dispatch
                .findNearestAvailable(booking.getVehicleType(), booking.getPickupLat(), booking.getPickupLng())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "No available driver for this vehicle type"));
        assignDriver(booking, driver);
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse assign(Long id, Long driverId) {
        Booking booking = load(id);
        requireStatus(booking, BookingStatus.REQUESTED);
        Driver driver = drivers.findById(driverId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Driver not found"));
        if (!driver.isAvailable()) {
            throw new ApiException(HttpStatus.CONFLICT, "Driver is not available");
        }
        assignDriver(booking, driver);
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse updateStatus(String email, boolean staff, Long id, BookingStatus target) {
        Booking booking = loadVisible(email, staff, id);
        if (!staff && target != BookingStatus.CANCELLED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Customers can only cancel their own bookings");
        }
        if (target == BookingStatus.ASSIGNED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use the dispatch or assign endpoints to assign a driver");
        }
        if (!booking.getStatus().canTransitionTo(target)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cannot move booking from " + booking.getStatus() + " to " + target);
        }
        booking.setStatus(target);
        if (target.isTerminal() && booking.getDriver() != null) {
            booking.getDriver().setAvailable(true);
        }
        return BookingResponse.from(booking);
    }

    private void assignDriver(Booking booking, Driver driver) {
        driver.setAvailable(false);
        booking.setDriver(driver);
        booking.setStatus(BookingStatus.ASSIGNED);
    }

    private void requireStatus(Booking booking, BookingStatus expected) {
        if (booking.getStatus() != expected) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Booking must be " + expected + " but is " + booking.getStatus());
        }
    }

    private Booking load(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    private Booking loadVisible(String email, boolean staff, Long id) {
        Booking booking = load(id);
        if (!staff && !booking.getCustomer().getEmail().equals(email)) {
            // Same response as missing to avoid leaking which ids exist.
            throw new ApiException(HttpStatus.NOT_FOUND, "Booking not found");
        }
        return booking;
    }
}
