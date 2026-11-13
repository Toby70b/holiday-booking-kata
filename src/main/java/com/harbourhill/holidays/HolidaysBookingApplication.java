package com.harbourhill.holidays;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HolidaysBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(HolidaysBookingApplication.class, args);
    }
}
