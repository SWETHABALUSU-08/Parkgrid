package com.parkgrid.booking.controller;

import com.parkgrid.booking.entity.Booking;
import com.parkgrid.booking.repo.BookingRepo;
import com.parkgrid.booking.client.ParkingClient;
import com.parkgrid.booking.client.AuthClient;
import com.parkgrid.booking.service.SmsService;
import com.parkgrid.booking.service.EmailService;
import jakarta.transaction.Transactional;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    final BookingRepo repo;
    final ParkingClient parking;
    final com.parkgrid.booking.client.BillingClient billing;
    final AuthClient auth;
    final SmsService sms;
    final EmailService email;

    public BookingController(
            BookingRepo r,
            ParkingClient p,
            com.parkgrid.booking.client.BillingClient b,
            AuthClient a,
            SmsService s,
            EmailService e) {
        repo = r;
        parking = p;
        billing = b;
        auth = a;
        sms = s;
        email = e;
    }

    record Req(
            Long userId,
            Long slotId,
            String vehicleNumber,
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {}

    @PostMapping
    @Transactional
    public ResponseEntity<?> create(
            @RequestHeader("X-User-Id") Long currentUser,
            @RequestBody Req x) {

        if (x.startTime() == null ||
                x.endTime() == null ||
                !x.startTime().isBefore(x.endTime())) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid booking time"));
        }

        Map<String, Object> slot;

        try {
            slot = parking.get(x.slotId());
        } catch (Exception e) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "Parking slot not found"));
        }

        if (!"AVAILABLE".equals(slot.get("status"))) {
            return ResponseEntity.status(409)
                    .body(Map.of("message", "Parking slot is not available"));
        }

        if (!repo.overlaps(
                x.slotId(),
                x.startTime(),
                x.endTime()).isEmpty()) {

            return ResponseEntity.status(409)
                    .body(Map.of(
                            "message",
                            "Parking slot is already reserved"
                    ));
        }

        Booking b = new Booking();

        b.setUserId(currentUser);
        b.setSlotId(x.slotId());
        b.setVehicleNumber(x.vehicleNumber());

        // Scheduled booking time
        b.setStartTime(x.startTime());
        b.setEndTime(x.endTime());

        b = repo.save(b);

        try {
            parking.status(x.slotId(), "RESERVED");
        } catch (Exception e) {

            repo.delete(b);

            return ResponseEntity.status(503)
                    .body(Map.of(
                            "message",
                            "Unable to reserve parking slot"
                    ));
        }

        // Send booking confirmation SMS after successful reservation.
        try {
            Map<String, Object> user = auth.getUser(currentUser);

            String phoneNumber =
                    user.get("phoneNumber") == null
                            ? ""
                            : user.get("phoneNumber").toString();

            sms.sendBookingConfirmation(
                    phoneNumber,
                    b.getId(),
                    b.getVehicleNumber()
            );

            String customerEmail =
                    user.get("email") == null
                            ? ""
                            : user.get("email").toString();

            email.sendBookingConfirmation(
                    customerEmail,
                    b.getId(),
                    b.getSlotId(),
                    b.getVehicleNumber(),
                    b.getStartTime().toString(),
                    b.getEndTime().toString()
            );

        } catch (Exception e) {
            // SMS failure must not cancel a successful booking.
            System.err.println(
                    "Unable to fetch customer phone/send SMS: "
                            + e.getMessage()
            );
        }

        return ResponseEntity.status(201).body(b);
    }


    private boolean canAccess(Booking b, Long userId, String role) {
        return "ADMIN".equals(role)
                || (b.getUserId() != null && b.getUserId().equals(userId));
    }
    @GetMapping("/my")
    public List<Booking> mine(
            @RequestHeader("X-User-Id") Long userId) {

        return repo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> one(
            @RequestHeader("X-User-Id") Long currentUser,
            @RequestHeader("X-User-Role") String currentRole,
            @PathVariable Long id) {

        return repo.findById(id)
                .map(b -> {
                    if (!canAccess(b, currentUser, currentRole)) {
                        return ResponseEntity.status(403)
                                .body(Map.of("message", "Access denied"));
                    }
                    return ResponseEntity.ok(b);
                })
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    @GetMapping("/all")
    public List<Booking> all() {
        return repo.findAll();
    }

    @PutMapping("/{id}/cancel")
    @Transactional
    public ResponseEntity<?> cancel(
            @RequestHeader("X-User-Id") Long currentUser,
            @RequestHeader("X-User-Role") String currentRole,
            @PathVariable Long id) {

        return repo.findById(id).map(b -> {

            if (b.getStatus() == Booking.Status.COMPLETED ||
                    b.getStatus() == Booking.Status.CANCELLED) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Booking cannot be cancelled"
                        ));
            }

            try {
                parking.status(
                        b.getSlotId(),
                        "AVAILABLE"
                );
            } catch (Exception e) {

                return ResponseEntity.status(503)
                        .body(Map.of(
                                "message",
                                "Unable to release parking slot"
                        ));
            }

            b.setStatus(Booking.Status.CANCELLED);
            repo.save(b);

            return ResponseEntity.ok(b);

        }).orElseGet(() ->
                ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/start")
    @Transactional
    public ResponseEntity<?> start(
            @RequestHeader("X-User-Id") Long currentUser,
            @RequestHeader("X-User-Role") String currentRole,
            @PathVariable Long id) {

        return repo.findById(id).map(b -> {

            if (!canAccess(b, currentUser, currentRole)) {
                return ResponseEntity.status(403)
                        .body(Map.of("message", "Access denied"));
            }

            if (b.getStatus() == Booking.Status.COMPLETED ||
                    b.getStatus() == Booking.Status.CANCELLED ||
                    b.getStatus() == Booking.Status.ACTIVE) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "This booking cannot be started"
                        ));
            }

            try {

                // Mark physical parking slot as occupied first
                parking.status(
                        b.getSlotId(),
                        "OCCUPIED"
                );

            } catch (Exception e) {

                return ResponseEntity.status(503)
                        .body(Map.of(
                                "message",
                                "Unable to mark parking slot as occupied"
                        ));
            }

            /*
             * IMPORTANT:
             * Replace scheduled start time with actual entry time.
             */
            LocalDateTime actualEntryTime = LocalDateTime.now();

            b.setStartTime(actualEntryTime);
            b.setStatus(Booking.Status.ACTIVE);

            repo.save(b);

            return ResponseEntity.ok(b);

        }).orElseGet(() ->
                ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/exit")
    @Transactional
    public ResponseEntity<?> exit(
            @RequestHeader("X-User-Id") Long currentUser,
            @RequestHeader("X-User-Role") String currentRole,
            @PathVariable Long id) {

        return repo.findById(id).map(b -> {

            if (!canAccess(b, currentUser, currentRole)) {
                return ResponseEntity.status(403)
                        .body(Map.of("message", "Access denied"));
            }

            if (b.getStatus() != Booking.Status.ACTIVE) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Only an ACTIVE booking can be completed"
                        ));
            }

            /*
             * Actual exit time.
             */
            LocalDateTime actualExitTime = LocalDateTime.now();

            /*
             * Safety check to prevent invalid billing.
             */
            if (b.getStartTime() == null ||
                    !b.getStartTime().isBefore(actualExitTime)) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Invalid parking duration"
                        ));
            }

            /*
             * Release the parking slot first.
             */
            try {

                parking.status(
                        b.getSlotId(),
                        "AVAILABLE"
                );

            } catch (Exception e) {

                return ResponseEntity.status(503)
                        .body(Map.of(
                                "message",
                                "Unable to release parking slot"
                        ));
            }

            /*
             * Update booking with actual exit time.
             */
            b.setEndTime(actualExitTime);
            b.setStatus(Booking.Status.COMPLETED);

            repo.save(b);

            /*
             * Automatically generate/update billing.
             */
            try {

                billing.calculate(
                        b.getUserId(),
                        Map.of(
                                "bookingId", b.getId(),
                                "userId", b.getUserId(),
                                "entryTime", b.getStartTime().toString(),
                                "exitTime", b.getEndTime().toString(),
                                "ratePerHour", 50
                        )
                );

            } catch (Exception e) {

                /*
                 * Booking is already completed and slot released.
                 * Return a clear response instead of silently hiding
                 * the billing failure.
                 */
                return ResponseEntity.ok(
                        Map.of(
                                "booking", b,
                                "billingStatus",
                                "Billing could not be generated"
                        )
                );
            }

            return ResponseEntity.ok(b);

        }).orElseGet(() ->
                ResponseEntity.notFound().build());
    }
}





