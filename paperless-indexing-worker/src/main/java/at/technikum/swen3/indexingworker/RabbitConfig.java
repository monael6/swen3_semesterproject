package at.technikum.swen3.indexingworker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** Same durable queue as in the OCR worker; declaring it twice is harmless. */
    @Bean
    Queue indexQueue(@Value("${paperless.queue.index}") String queueName) {
        return new Queue(queueName, true);
    }

    /** Reads the JSON payload into the listener's parameter type and ignores the sender's class name. */
    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
