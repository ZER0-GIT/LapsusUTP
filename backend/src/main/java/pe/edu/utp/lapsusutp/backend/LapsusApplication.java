package pe.edu.utp.lapsusutp.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
public class LapsusApplication {
    public static void main(String[] args) {
        SpringApplication.run(LapsusApplication.class, args);
    }
}
