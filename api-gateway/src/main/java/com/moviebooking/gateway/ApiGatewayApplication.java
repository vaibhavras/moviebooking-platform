package com.moviebooking.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
// authorization via JWT token can be done here with roles, and url with role based routing.
// further between microservices mTLS should work fine. (SideCar pattern)
// On load increase horizontal scaling can be done.