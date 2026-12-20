package com.cabservice.web;

import com.cabservice.dto.DriverResponse;
import com.cabservice.repository.DriverRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff-only driver list (used by the dispatcher UI for manual assignment). */
@RestController
@RequestMapping("/api/v1/drivers")
public class DriverController {

    private final DriverRepository drivers;

    public DriverController(DriverRepository drivers) {
        this.drivers = drivers;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<DriverResponse> list() {
        return drivers.findAllByOrderByIdAsc().stream().map(DriverResponse::from).toList();
    }
}
