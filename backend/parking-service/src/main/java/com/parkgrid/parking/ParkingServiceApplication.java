package com.parkgrid.parking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.CommandLineRunner;

import com.parkgrid.parking.repo.*;
import com.parkgrid.parking.entity.*;

@SpringBootApplication
public class ParkingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParkingServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seed(ZoneRepo z, SlotRepo s) {
        return args -> {

            if (z.count() == 0) {

                ParkingZone zone = new ParkingZone();
                zone.setName("ParkGrid Central");
                zone.setLocation("KL University");
                zone.setCapacity(20);

                zone = z.save(zone);

                for (int i = 1; i <= 20; i++) {

                    ParkingSlot x = new ParkingSlot();

                    x.setZoneId(zone.getId());
                    x.setSlotNumber("A" + i);

                    // Set initial slot status
                    x.setStatus(ParkingSlot.Status.AVAILABLE);

                    s.save(x);
                }
            }
        };
    }
}
