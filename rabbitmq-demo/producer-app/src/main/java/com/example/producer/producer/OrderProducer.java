package com.example.producer.producer;

import com.example.producer.config.RabbitConstants;
import com.example.producer.event.OrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * LE producteur de messages proprement dit.
 *
 * Toute la publication se joue en UNE ligne :
 *
 *   rabbitTemplate.convertAndSend(exchange, routingKey, message);
 *
 * 1) convertAndSend serialise l'objet Java en JSON
 *    (via le Jackson2JsonMessageConverter configure dans RabbitConfig)
 * 2) il publie ce JSON sur l'Exchange avec la routing key
 * 3) RabbitMQ route le message vers la/les queue(s) liee(s)
 *    avec cette meme routing key ("order.created")
 *
 * Le producer ne connait NI la queue NI le consumer :
 * c'est le couplage faible qui rend l'architecture decouplée.
 */
@Service
public class OrderProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public OrderProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendOrderCreated(OrderEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitConstants.EXCHANGE_NAME,   // sur quel Exchange publier
                RabbitConstants.ROUTING_KEY,     // etiquette de routage
                event);                          // l'objet a serialiser en JSON

        log.info("[PRODUCER] Evenement publie -> exchange='{}' routingKey='{}' event={}",
                RabbitConstants.EXCHANGE_NAME, RabbitConstants.ROUTING_KEY, event);
    }
}
