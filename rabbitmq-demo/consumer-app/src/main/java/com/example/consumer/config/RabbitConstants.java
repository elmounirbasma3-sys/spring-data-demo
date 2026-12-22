package com.example.consumer.config;

/**
 * Noms de l'infrastructure RabbitMQ — COPIE CONFORME du producteur.
 *
 * ⚠️ Ces 3 valeurs doivent etre STRICTEMENT IDENTIQUES a celles
 * du producer-app :
 *   - EXCHANGE_NAME : l'Exchange ou le producer publie
 *   - QUEUE_NAME    : la queue que ce consumer ecoute
 *   - ROUTING_KEY   : l'etiquette qui relie l'exchange a la queue
 *
 * Si une seule lettre differe, le binding ne correspond plus
 * et les messages ne sont routes nulle part.
 */
public final class RabbitConstants {

    private RabbitConstants() {
        // classe de constantes : pas d'instanciation
    }

    /** L'Exchange de type "direct" ou le producer publie. */
    public static final String EXCHANGE_NAME = "order.exchange";

    /** La Queue durable que @RabbitListener va ecouter. */
    public static final String QUEUE_NAME = "order.queue";

    /** La Routing Key utilisee par le binding exchange -> queue. */
    public static final String ROUTING_KEY = "order.created";
}
