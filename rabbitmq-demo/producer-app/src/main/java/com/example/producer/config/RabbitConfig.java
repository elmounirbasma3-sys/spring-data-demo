package com.example.producer.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declaration de TOUTE l'infrastructure RabbitMQ necessaire,
 * sous forme de beans Spring.
 *
 * Au demarrage, Spring Boot (via RabbitAdmin) voit ces beans et
 * envoie les commandes AMQP "declare exchange / queue / binding"
 * au broker. C'est ide pendant le developpement : aucun script
 * manuel dans l'interface RabbitMQ.
 *
 * Le consumer contient EXACTEMENT la meme configuration :
 * RabbitMQ accepte les declarations identiques (idempotent),
 * donc les deux applications peuvent demarrer dans n'importe
 * quel ordre.
 */
@Configuration
public class RabbitConfig {

    /** 1) L'Exchange de type DIRECT.
     *  Un exchange direct route le message vers la queue liee
     *  avec EXACTEMENT la meme routing key que celle du message.
     *  durable = survit a un redemarrage de RabbitMQ. */
    @Bean
    public DirectExchange orderExchange() {
        return new DirectExchange(RabbitConstants.EXCHANGE_NAME, true, false);
    }

    /** 2) La Queue durable : les messages restent stockes meme si
     *  le consumer est arrete (c'est tout l'interet de l'asynchrone). */
    @Bean
    public Queue orderQueue() {
        return QueueBuilder.durable(RabbitConstants.QUEUE_NAME).build();
    }

    /** 3) Le Binding : le "branchement" queue <-> exchange,
     *  avec la routing key qui servira de filtre. */
    @Bean
    public Binding orderBinding(Queue orderQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(orderQueue)
                .to(orderExchange)
                .with(RabbitConstants.ROUTING_KEY);
    }

    /** 4) Le convertisseur JSON : sans lui, RabbitTemplate enverrait
     *  l'objet Java serialise par defaut (binaire Java, illisible).
     *  Avec lui, l'evenement part en JSON et arrive en JSON
     *  chez le consumer, ou il sera re-deserialise en objet Java. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /** 5) Le RabbitTemplate : LE composant qui publie les messages.
     *  On lui branche notre convertisseur JSON pour qu'il
     *  transforme les objets Java en JSON avant l'envoi. */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
