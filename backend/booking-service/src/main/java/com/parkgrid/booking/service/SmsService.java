package com.parkgrid.booking.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsService {

    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private final boolean enabled;

    public SmsService(
            @Value("${twilio.account-sid:}") String accountSid,
            @Value("${twilio.auth-token:}") String authToken,
            @Value("${twilio.from-number:}") String fromNumber,
            @Value("${twilio.enabled:false}") boolean enabled
    ) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
        this.enabled = enabled;
    }

    public void sendBookingConfirmation(
            String phoneNumber,
            Long bookingId,
            String vehicleNumber
    ) {

        if (!enabled) {
            System.out.println("SMS disabled - booking confirmation not sent.");
            return;
        }

        if (phoneNumber == null || phoneNumber.isBlank()) {
            System.out.println("No phone number available for booking " + bookingId);
            return;
        }

        try {
            Twilio.init(accountSid, authToken);

            String message =
                    "ParkGrid Booking Confirmed! " +
                    "Booking #" + bookingId +
                    ", Vehicle: " + vehicleNumber +
                    ". Your parking slot has been reserved.";

            Message.creator(
                    new PhoneNumber("+91" + phoneNumber),
                    new PhoneNumber(fromNumber),
                    message
            ).create();

            System.out.println(
                    "Booking confirmation SMS sent for booking " + bookingId
            );

        } catch (Exception e) {

            System.err.println(
                    "SMS sending failed for booking " + bookingId +
                    ": " + e.getMessage()
            );
        }
    }
}
