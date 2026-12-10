package com.osen.sistema_reservas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class SistemaReservasApplication {

	public static void main(String[] args) {
		SpringApplication.run(SistemaReservasApplication.class, args);
	}

}
