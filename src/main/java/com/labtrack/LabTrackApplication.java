package com.labtrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LabTrackApplication {
    public static void main(String[] args) {
        SpringApplication.run(LabTrackApplication.class, args);
    }
}
