package com.example.producer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application PRODUCTRICE (producer).
 *
 * Son seul travail : transformer une action metier
 * ("une commande vient d'etre creee") en EVENEMENT publie
 * dans RabbitMQ. Elle ne connait pas le consumer :
 * elle publie vers un Exchange, RabbitMQ se charge du reste.
 */
@SpringBootApplication
public class ProducerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProducerApplication.class, args);
    }
}
