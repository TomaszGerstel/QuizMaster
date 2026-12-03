package com.tgerstel.quizmaster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
// No username/password users: actors authenticate with header tokens (access.adapter.security), so Spring Boot's
// generated default user is not wanted.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class QuizMasterApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuizMasterApplication.class, args);
    }

}
