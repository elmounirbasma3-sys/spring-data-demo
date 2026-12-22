package com.example.producer.dto;

/**
 * Corps de la requete HTTP recu par le producteur :
 *   POST /api/orders
 *   {"customerName":"Sara","product":"Livre Spring Data","quantity":2,"price":19.99}
 *
 * C'est l'entree "externe" (ce que l'utilisateur envoie),
 * differente de l'evenement interne OrderEvent publie dans RabbitMQ.
 */
public record CreateOrderRequest(
        String customerName,
        String product,
        int quantity,
        double price
) {
}
