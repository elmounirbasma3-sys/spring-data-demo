package com.example.producer.config;

/**
 * Noms de l'infrastructure RabbitMQ partagee avec le consumer.
 *
 * ⚠️ LE POINT LE PLUS IMPORTANT DE CETTE DEMO :
 * ces 3 valeurs doivent etre STRICTEMENT IDENTIQUES dans
 * producer-app et consumer-app. Ce sont elles qui font le lien :
 *
 *   producer publie sur  EXCHANGE_NAME  avec ROUTING_KEY
 *   consumer declare     QUEUE_NAME liee a EXCHANGE_NAME via ROUTING_KEY
 *
 * Si un nom differe (une faute de frappe suffit), le message
 * n'est route nulle part et disparait silencieusement.
 */
public final class RabbitConstants {

    private RabbitConstants() {
        // classe de constantes : pas d'instanciation
    }

    /** L'Exchange : la "boite aux lettres" generale ou le producer publie. */
    public static final String EXCHANGE_NAME = "order.exchange";

    /** La Queue : la file ou les messages attendent d'etre consommes. */
    public static final String QUEUE_NAME = "order.queue";

    /** La Routing Key : l'etiquette du message, utilisee par l'Exchange
     *  "direct" pour choisir la queue de destination. */
    public static final String ROUTING_KEY = "order.created";
}
