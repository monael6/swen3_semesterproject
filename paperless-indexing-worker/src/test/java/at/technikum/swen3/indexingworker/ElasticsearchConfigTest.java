package at.technikum.swen3.indexingworker;

import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.json.stream.JsonGenerator;
import org.junit.jupiter.api.Test;

import java.io.StringWriter;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ElasticsearchConfigTest {
    @Test
    void writesIndexedAtAsIsoDate() {
        JsonMapper springLikeMapper = JsonMapper.builder().findAndAddModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
        JacksonJsonpMapper mapper = new ElasticsearchConfig().jsonpMapper(springLikeMapper);

        StringWriter json = new StringWriter();
        try (JsonGenerator generator = mapper.jsonProvider().createGenerator(json)) {
            mapper.serialize(new IndexedDocument(7L, "hello.pdf", "Hello World",
                    Instant.parse("2026-12-01T10:00:00Z")), generator);
        }

        assertTrue(json.toString().contains("\"indexedAt\":\"2026-12-01T10:00:00Z\""), json.toString());
    }
}
