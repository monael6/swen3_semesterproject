package at.technikum.swen3.indexingworker;

import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ElasticsearchConfig {

    /**
     * Spring Boot's default mapper for the Elasticsearch client cannot write {@code Instant}.
     * Using Spring's ObjectMapper instead writes dates as ISO strings, like in the RabbitMQ messages.
     */
    @Bean
    JacksonJsonpMapper jsonpMapper(ObjectMapper objectMapper) {
        return new JacksonJsonpMapper(objectMapper.copy());
    }
}
