package com.cabservice.web;

import com.cabservice.dto.FareQuote;
import com.cabservice.dto.FareRequest;
import com.cabservice.service.FareService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public REST fare contract (same quote logic as the SOAP endpoint). */
@RestController
@RequestMapping("/api/v1/fare")
public class FareController {

    private final FareService fares;

    public FareController(FareService fares) {
        this.fares = fares;
    }

    @GetMapping
    public FareQuote quote(@RequestParam String vehicleType,
                           @RequestParam BigDecimal distanceKm,
                           @RequestParam(defaultValue = "false") boolean peak) {
        return fares.quote(vehicleType, distanceKm, peak);
    }

    @PostMapping
    public FareQuote quote(@Valid @RequestBody FareRequest request) {
        return fares.quote(request.vehicleType(), request.distanceKm(), Boolean.TRUE.equals(request.peak()));
    }
}
