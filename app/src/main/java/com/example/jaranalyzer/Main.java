package com.example.jaranalyzer;

import com.example.jaranalyzer.core.CoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;

@SpringBootApplication(scanBasePackages = "com.example.jaranalyzer")
public class Main {

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

}