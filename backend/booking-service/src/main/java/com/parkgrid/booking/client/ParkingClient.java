package com.parkgrid.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@FeignClient(name = "PARKING-SERVICE")
public interface ParkingClient {

    @GetMapping("/api/parking/slots/{id}")
    Map<String, Object> get(@PathVariable("id") Long id);

    @PutMapping("/api/parking/slots/{id}/status")
    Map<String, Object> status(
            @PathVariable("id") Long id,
            @RequestParam("value") String value
    );
}
