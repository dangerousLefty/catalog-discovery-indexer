package com.hamza.catalogdiscoveryindexer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class CatalogDiscoveryIndexerApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogDiscoveryIndexerApplication.class, args);
    }
}
