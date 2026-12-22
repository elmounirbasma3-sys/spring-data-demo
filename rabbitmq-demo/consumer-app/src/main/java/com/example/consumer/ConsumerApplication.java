package com.example.consumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application CONSOMMATRICE (consumer).
 *
 * Son travail : ecouter la queue RabbitMQ en permanence et
 * traiter chaque evenement recu (ici : simuler le traitement
 * d'une commande creee). Elle n'a pas de serveur web :
 * elle est entierement drivee par les messages entrants.
 *
 * Note : l'application reste en vie grace aux threads d'ecoute
 * RabbitMQ (les SimpleMessageListenerContainers), meme sans web.
 */
@SpringBootApplication
public class ConsumerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsumerApplication.class, args);
    }
}
