package dev.jotadev.leadback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LeadbackApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(LeadbackApiApplication.class, args);
    }
}
