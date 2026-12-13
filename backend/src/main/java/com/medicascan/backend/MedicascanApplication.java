package com.medicascan.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication   // active l'auto-configuration et le scan des composants
public class MedicascanApplication {

	public static void main(String[] args) {
		SpringApplication.run(MedicascanApplication.class, args);
	}
}