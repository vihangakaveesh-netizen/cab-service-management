package com.cabservice.web;

import com.cabservice.dto.AssignRequest;
import com.cabservice.dto.BookingRequest;
import com.cabservice.dto.BookingResponse;
import com.cabservice.dto.StatusRequest;
import com.cabservice.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookings;

    public BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(Authentication auth, @Valid @RequestBody BookingRequest request) {
        return bookings.create(auth.getName(), request);
    }

    @GetMapping
    public List<BookingResponse> list(Authentication auth) {
        return bookings.list(auth.getName(), isStaff(auth));
    }

    @GetMapping("/{id}")
    public BookingResponse get(Authentication auth, @PathVariable Long id) {
        return bookings.get(auth.getName(), isStaff(auth), id);
    }

    @PostMapping("/{id}/dispatch")
    public BookingResponse dispatch(@PathVariable Long id) {
        return bookings.autoDispatch(id);
    }

    @PostMapping("/{id}/assign")
    public BookingResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        return bookings.assign(id, request.driverId());
    }

    @PatchMapping("/{id}/status")
    public BookingResponse updateStatus(Authentication auth, @PathVariable Long id,
                                        @Valid @RequestBody StatusRequest request) {
        return bookings.updateStatus(auth.getName(), isStaff(auth), id, request.status());
    }

    static boolean isStaff(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DISPATCHER") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}
