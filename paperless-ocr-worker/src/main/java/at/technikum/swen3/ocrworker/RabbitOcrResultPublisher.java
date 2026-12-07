package at.technikum.swen3.ocrworker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Hands the OCR result to the indexing worker via the queue "paperless.queue.index". */
@Component
public class RabbitOcrResultPublisher implements OcrResultPublisher {
    private static final Logger log = LoggerFactory.getLogger(RabbitOcrResultPublisher.class);
    private final RabbitTemplate rabbitTemplate;
    private final String queueName;

    public RabbitOcrResultPublisher(RabbitTemplate rabbitTemplate,
                                    @Value("${paperless.queue.index}") String queueName) {
        this.rabbitTemplate = rabbitTemplate;
        this.queueName = queueName;
    }

    @Override
    public void publish(IndexJobMessage message) {
        rabbitTemplate.convertAndSend(queueName, message);
        log.info("Sent OCR result of document id={} ({} characters) to queue '{}'",
                message.documentId(), message.content().length(), queueName);
    }
}
