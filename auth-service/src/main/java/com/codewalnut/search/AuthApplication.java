package com.codewalnut.search;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }

    @Bean
    ApplicationRunner seedUsers(UserRepository users) {
        var encoder = new BCryptPasswordEncoder();
        return args -> {
            users.findById("viewer").orElseGet(() ->
                users.save(new UserAccount("viewer", encoder.encode("ViewerDemo123!"), "VIEWER")));
            users.findById("admin").orElseGet(() ->
                users.save(new UserAccount("admin", encoder.encode("AdminDemo123!"), "ADMIN")));
        };
    }
}
