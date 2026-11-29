package com.parkgrid.parking.controller;

import com.parkgrid.parking.entity.ParkingSlot;
import com.parkgrid.parking.entity.ParkingZone;
import com.parkgrid.parking.repo.SlotRepo;
import com.parkgrid.parking.repo.ZoneRepo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    final ZoneRepo zones;
    final SlotRepo slots;

    public ParkingController(ZoneRepo z, SlotRepo s) {
        zones = z;
        slots = s;
    }

    @GetMapping("/zones")
    List<ParkingZone> zones() {
        return zones.findAll();
    }

    @PostMapping("/zones")
    ResponseEntity<ParkingZone> add(@RequestBody ParkingZone z) {

        if (z.getCapacity() <= 0) {
            return ResponseEntity.badRequest().build();
        }

        ParkingZone savedZone = zones.save(z);

        List<ParkingSlot> newSlots = new ArrayList<>();

        for (int i = 1; i <= savedZone.getCapacity(); i++) {
            newSlots.add(
                new ParkingSlot(
                    "A" + i,
                    savedZone.getId()
                )
            );
        }

        slots.saveAll(newSlots);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedZone);
    }

    @PutMapping("/zones/{id}")
    ParkingZone edit(
            @PathVariable Long id,
            @RequestBody ParkingZone x
    ) {
        x.setId(id);
        return zones.save(x);
    }

    @DeleteMapping("/zones/{id}")
    void del(@PathVariable Long id) {
        slots.findByZoneId(id).forEach(slots::delete);
        zones.deleteById(id);
    }

    @GetMapping("/zones/{zoneId}/slots")
    List<ParkingSlot> zoneSlots(@PathVariable Long zoneId) {
        return slots.findByZoneId(zoneId);
    }

    @GetMapping("/slots/available")
    List<ParkingSlot> available() {
        return slots.findByStatus(ParkingSlot.Status.AVAILABLE);
    }

    @PostMapping("/slots")
    ResponseEntity<ParkingSlot> addSlot(
            @RequestBody ParkingSlot s
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(slots.save(s));
    }

    @PutMapping("/slots/{id}")
    ParkingSlot editSlot(
            @PathVariable Long id,
            @RequestBody ParkingSlot x
    ) {
        x.setId(id);
        return slots.save(x);
    }

    @DeleteMapping("/slots/{id}")
    void delSlot(@PathVariable Long id) {
        slots.deleteById(id);
    }

    @GetMapping("/slots/{id}")
    ResponseEntity<?> getSlot(@PathVariable Long id) {
        return slots.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    @PutMapping("/slots/{id}/status")
    ResponseEntity<?> status(
            @PathVariable Long id,
            @RequestParam ParkingSlot.Status value
    ) {
        return slots.findById(id)
                .map(s -> {
                    s.setStatus(value);
                    return ResponseEntity.ok(slots.save(s));
                })
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    @GetMapping("/occupancy")
    Map<String, Object> occupancy() {

        long total = slots.count();
        long available =
                slots.countByStatus(ParkingSlot.Status.AVAILABLE);
        long occupied =
                slots.countByStatus(ParkingSlot.Status.OCCUPIED);
        long reserved =
                slots.countByStatus(ParkingSlot.Status.RESERVED);
        long maintenance =
                slots.countByStatus(ParkingSlot.Status.MAINTENANCE);

        return Map.of(
                "totalSlots", total,
                "availableSlots", available,
                "occupiedSlots", occupied,
                "reservedSlots", reserved,
                "maintenanceSlots", maintenance,
                "occupancyPercentage",
                total == 0
                        ? 0
                        : (occupied * 100.0 / total)
        );
    }
}
