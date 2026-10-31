package com.github.sbonjour.my_cloud.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

/**
 * RabbitMQ configuration: declares the queues and the message converter used
 * by the application.
 */
@Configuration
public class RabbitMQConfig {

    /** Name of the queue holding the requests for thumbnail generation. */
    public static final String THUMBNAIL_QUEUE = "thumbnail-generation";

    /**
     * Declares the queue used for thumbnail generation.
     * The queue is durable, so it survives a restart of the broker.
     * It is created on the broker at startup if it does not exist yet.
     *
     * @return the thumbnail generation queue
     */
    @Bean
    public Queue thumbnailQueue() {
        return new Queue(THUMBNAIL_QUEUE, true);
    }

    /**
     * Defines the converter used to serialize messages to JSON when they are
     * sent, and to deserialize them when they are received.
     * Spring Boot automatically applies it to the {@code RabbitTemplate} and to
     * the listeners.
     *
     * @return the JSON message converter
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}