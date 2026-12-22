package com.example.springdata;

import com.example.springdata.service.QueryDemoService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Lance la demo au demarrage de l'application (desactive pendant les tests). */
@Component
@Profile("!test")
public class DemoRunner implements CommandLineRunner {

    private final QueryDemoService demo;

    public DemoRunner(QueryDemoService demo) {
        this.demo = demo;
    }

    @Override
    public void run(String... args) {
        demo.runAll();
    }
}
