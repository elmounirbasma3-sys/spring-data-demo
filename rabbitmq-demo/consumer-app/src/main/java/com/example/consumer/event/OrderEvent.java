package com.example.consumer.event;

/**
 * Copie du contrat d'evenement cote producer.
 *
 * Ce que RabbitMQ transporte, c'est du JSON :
 *   {"orderId":"...","customerName":"Sara","product":"Livre",
 *    "quantity":2,"price":19.99,"status":"CREATED","createdAt":"..."}
 *
 * Le Jackson2JsonMessageConverter du consumer deserialise ce JSON
 * vers CETTE classe. Conditions pour que ca marche :
 *   - memes noms de champs que dans le JSON emis par le producer
 *   - memes types (String, int, double...)
 * Le nom du package / de la classe n'a pas d'importance.
 *
 * En entreprise on eviterait cette duplication en extrayant
 * OrderEvent dans une bibliotheque partagee (module Maven commun),
 * mais la duplication explicite est parfaite pour apprendre :
 * elle rend visible le "contrat" entre les deux applications.
 */
public record OrderEvent(
        String orderId,
        String customerName,
        String product,
        int quantity,
        double price,
        String status,
        String createdAt
) {
}
