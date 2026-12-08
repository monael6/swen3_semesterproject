package at.technikum.swen3.ocrworker;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Instant;

import static org.mockito.Mockito.*;

class RabbitOcrResultPublisherTest {
    @Test
    void sendsResultToIndexQueue() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        IndexJobMessage message = new IndexJobMessage(7L, "hello.pdf", "Hello World", Instant.now());

        new RabbitOcrResultPublisher(rabbitTemplate, "index-jobs").publish(message);

        verify(rabbitTemplate).convertAndSend("index-jobs", message);
    }
}
