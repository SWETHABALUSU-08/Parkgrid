package com.parkgrid.booking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String fromEmail;
    private final boolean enabled;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${mail.username:}") String fromEmail,
            @Value("${mail.enabled:false}") boolean enabled
    ) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
        this.enabled = enabled;
    }

    public void sendBookingConfirmation(
            String customerEmail,
            Long bookingId,
            Long slotId,
            String vehicleNumber,
            String startTime,
            String endTime
    ) {

        if (!enabled) {
            System.out.println("Email disabled - booking confirmation not sent.");
            return;
        }

        if (customerEmail == null || customerEmail.isBlank()) {
            System.out.println("No email address available for booking " + bookingId);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();

            message.setFrom(fromEmail);
            message.setTo(customerEmail);
            message.setSubject("ParkGrid Booking Confirmed - #" + bookingId);

            message.setText(
                    "Hello,\n\n" +
                    "Your ParkGrid parking booking has been confirmed.\n\n" +
                    "Booking ID: #" + bookingId + "\n" +
                    "Parking Slot ID: " + slotId + "\n" +
                    "Vehicle Number: " + vehicleNumber + "\n" +
                    "Start Time: " + startTime + "\n" +
                    "End Time: " + endTime + "\n\n" +
                    "Your parking slot has been successfully reserved.\n\n" +
                    "Thank you for using ParkGrid Solutions."
            );

            mailSender.send(message);

            System.out.println(
                    "Booking confirmation email sent for booking " + bookingId
            );

        } catch (Exception e) {
            System.err.println(
                    "Email sending failed for booking " + bookingId +
                    ": " + e.getMessage()
            );
        }
    }
}
