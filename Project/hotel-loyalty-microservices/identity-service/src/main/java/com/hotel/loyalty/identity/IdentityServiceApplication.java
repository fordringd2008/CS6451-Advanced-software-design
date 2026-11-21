package com.hotel.loyalty.identity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Identity service: owns user accounts and credentials, runs the login
 * chain of responsibility and issues the JWT every other service trusts.
 *
 * @since 2.0
 */
@SpringBootApplication
public class IdentityServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityServiceApplication.class, args);
    }
}
