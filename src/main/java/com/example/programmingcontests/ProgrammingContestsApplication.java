package com.example.programmingcontests;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ProgrammingContestsApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProgrammingContestsApplication.class, args);
	}

}
