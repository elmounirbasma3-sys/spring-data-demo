package com.example.producer.event;

/**
 * L'evenement metier publie dans RabbitMQ : "une commande a ete creee".
 *
 * C'est un simple record Java : il sera serialise en JSON par
 * Jackson2JsonMessageConverter avant l'envoi, par exemple :
 *
 *   {"orderId":"...","customerName":"Sara","product":"Livre",
 *    "quantity":2,"price":19.99,"status":"CREATED","createdAt":"2026-..."}
 *
 * ⚠️ CONTRAT PARTAGE : le consumer possede une classe OrderEvent
 * avec EXACTEMENT les memes champs (memes noms, memes types).
 * Le nom de la classe n'a aucune importance, seul le JSON compte.
 * En entreprise, on mettrait souvent cette classe dans un module
 * partage commun aux deux applications.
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
