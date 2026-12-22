package com.example.consumer.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Meme declaration d'infrastructure que cote producer.
 *
 * Pourquoi redeclarer les memes beans ici ?
 * - RabbitMQ stocke les declarations : redeclarer a l'identique
 *   est sans effet (idempotent). Chaque application devient
 *   autonome : elle peut demarrer en premiere et creer
 *   l'infrastructure dont elle a besoin.
 * - ⚠️ Si les arguments different (ex: durable=true dans une app
 *   et false dans l'autre), RabbitMQ rejette la deuxieme
 *   declaration avec une erreur PRECONDITION_FAILED.
 *
 * @EnableRabbit active le traitement des annotations @RabbitListener
 * (Spring Boot le ferait aussi via son auto-configuration,
 * mais l'expliciter rend la demo plus claire).
 */
@Configuration
@EnableRabbit
public class RabbitConfig {

    /** 1) Meme Exchange "direct", meme nom, meme caractere durable. */
    @Bean
    public DirectExchange orderExchange() {
        return new DirectExchange(RabbitConstants.EXCHANGE_NAME, true, false);
    }

    /** 2) Meme Queue durable. */
    @Bean
    public Queue orderQueue() {
        return QueueBuilder.durable(RabbitConstants.QUEUE_NAME).build();
    }

    /** 3) Meme Binding avec la meme routing key. */
    @Bean
    public Binding orderBinding(Queue orderQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(orderQueue)
                .to(orderExchange)
                .with(RabbitConstants.ROUTING_KEY);
    }

    /** 4) Meme convertisseur JSON : il servira ICI a transformer
     *  le JSON recu en objet OrderEvent recu par le listener. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /** 5) La fabrique de conteneurs d'ecoute : c'est ce composant
     *  (SimpleRabbitListenerContainerFactory) qui, en coulisses,
     *  ouvre une connexion, ecoute la queue en boucle, recupere
     *  chaque message, le deserialise en OrderEvent et appelle
     *  notre methode @RabbitListener. On lui branche le meme
     *  convertisseur JSON que le producer. */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter) {

        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        // Acquittement AUTO (defaut) : le message est confirme au broker
        // uniquement si notre methode listener se termine sans exception.
        // En cas d'exception, le message est rejete/requeue.
        return factory;
    }
}
