package org.example;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class FundooNotesApplication {
    public static void main(String[] args) {
        SpringApplication.run(FundooNotesApplication.class,args);

        System.out.println("Spring Boot is running");
    }
}
