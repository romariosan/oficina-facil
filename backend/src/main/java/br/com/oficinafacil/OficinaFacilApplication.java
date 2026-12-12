package br.com.oficinafacil;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OficinaFacilApplication {

    public static void main(String[] args) {
        SpringApplication.run(OficinaFacilApplication.class, args);
    }
}
