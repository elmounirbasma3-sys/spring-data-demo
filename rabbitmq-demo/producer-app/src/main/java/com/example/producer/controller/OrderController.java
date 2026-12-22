package com.example.producer.controller;

import com.example.producer.dto.CreateOrderRequest;
import com.example.producer.event.OrderEvent;
import com.example.producer.producer.OrderProducer;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * Point d'entree HTTP du producteur.
 *
 * Dans une vraie application, ce controller serait appele par
 * le service qui cree la commande en base de donnees : juste
 * apres le save(), on publierait l'evenement "order.created".
 * Ici, pas de base : la requete HTTP joue le role de declencheur,
 * ce qui permet de tester facilement avec curl / Postman.
 *
 * POST /api/orders
 * {"customerName":"Sara","product":"Livre Spring Data","quantity":2,"price":19.99}
 *
 * La reponse revient immediatement : le producteur n'attend PAS
 * que le consumer ait traite le message. C'est l'asynchrone.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderProducer orderProducer;

    public OrderController(OrderProducer orderProducer) {
        this.orderProducer = orderProducer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderEvent createOrder(@RequestBody CreateOrderRequest request) {

        // 1) Construire l'evenement metier a partir de la requete
        OrderEvent event = new OrderEvent(
                UUID.randomUUID().toString(),
                request.customerName(),
                request.product(),
                request.quantity(),
                request.price(),
                "CREATED",
                Instant.now().toString()
        );

        // 2) Publier l'evenement dans RabbitMQ
        orderProducer.sendOrderCreated(event);

        // 3) Repondre a l'appelant sans attendre le consumer
        return event;
    }
}
