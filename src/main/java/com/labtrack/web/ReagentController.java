package com.labtrack.web;

import com.labtrack.service.ReagentReservationService;
import com.labtrack.service.ReservationRequest;
import com.labtrack.service.ReservationResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class ReagentController {
    private final ReagentReservationService service;

    public ReagentController(ReagentReservationService service) {
        this.service = service;
    }

    @PostMapping
    public ReservationResult reserve(@RequestBody ReservationRequest req) {
        return service.reserve(req);
    }
}
