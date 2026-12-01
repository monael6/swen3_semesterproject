package at.technikum.swen3.indexingworker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The OCR worker sends JSON with its own type header; the indexing worker must still read it. */
class IndexJobMessageConversionTest {
    @Test
    void readsJsonFromOcrWorkerIntoOwnRecord() throws Exception {
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        MessageConverter converter = new RabbitConfig().jsonMessageConverter(mapper);

        String json = """
                {"documentId":7,"fileName":"hello.pdf","content":"Hello World",
                 "processedAt":"2026-12-01T15:00:00Z"}""";
        MessageProperties properties = new MessageProperties();
        properties.setContentType("application/json");
        properties.setHeader("__TypeId__", "at.technikum.swen3.ocrworker.IndexJobMessage");
        Method listener = IndexJobListener.class.getMethod("onMessage", IndexJobMessage.class);
        properties.setInferredArgumentType(listener.getGenericParameterTypes()[0]);

        IndexJobMessage job = (IndexJobMessage) converter.fromMessage(
                new Message(json.getBytes(StandardCharsets.UTF_8), properties));

        assertEquals(7L, job.documentId());
        assertEquals("Hello World", job.content());
    }
}
