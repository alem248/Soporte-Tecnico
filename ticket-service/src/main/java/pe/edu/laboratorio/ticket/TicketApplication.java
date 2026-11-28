package pe.edu.laboratorio.ticket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackageClasses = TicketApplication.class)
public class TicketApplication {
    public static void main(String[] args) { SpringApplication.run(TicketApplication.class, args); }
}
