package com.example.consumer.listener;

import com.example.consumer.config.RabbitConstants;
import com.example.consumer.event.OrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * LE consommateur de messages.
 *
 * L'annotation @RabbitListener(queues = "order.queue") dit a Spring :
 * "des qu'un message arrive dans cette queue, deserialise-le en
 * OrderEvent et appelle cette methode".
 *
 * En coulisses, Spring a demarre un SimpleMessageListenerContainer
 * qui boucle en permanence :
 *   attendre un message -> le retirer de la queue
 *   -> JSON -> OrderEvent (Jackson) -> appeler handleOrderCreated()
 *   -> si la methode se termine sans exception : acquitter (ACK)
 *      le message au broker, il est alors definitivement supprime
 *   -> si exception : le message est rejete (NACK/requeue par defaut)
 *
 * Ici le "traitement metier" est simule par des logs + un calcul.
 * Dans une vraie application, ce serait par exemple :
 * decremeter un stock, envoyer un email de confirmation,
 * enregistrer la commande dans un autre service, etc.
 */
@Component
public class OrderListener {

    private static final Logger log = LoggerFactory.getLogger(OrderListener.class);

    @RabbitListener(queues = RabbitConstants.QUEUE_NAME)
    public void handleOrderCreated(OrderEvent event) {

        double total = event.quantity() * event.price();

        log.info("[CONSUMER] Evenement recu depuis la queue '{}' : {}", RabbitConstants.QUEUE_NAME, event);
        log.info("[CONSUMER] Traitement : commande {} de {} -> {} x {} (total = {} EUR)",
                event.orderId(), event.customerName(), event.quantity(), event.product(), total);
        // ICI : votre logique metier (sauvegarde, email, stock...)
    }
}
