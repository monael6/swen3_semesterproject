package at.technikum.swen3.indexingworker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Consumes OCR results from RabbitMQ and writes them to the search index. */
@Component
public class IndexJobListener {
    private static final Logger log = LoggerFactory.getLogger(IndexJobListener.class);
    private final DocumentIndexer indexer;

    public IndexJobListener(DocumentIndexer indexer) { this.indexer = indexer; }

    @RabbitListener(queues = "${paperless.queue.index}")
    public void onMessage(IndexJobMessage job) {
        if (job == null || job.documentId() == null) {
            log.warn("Rejected invalid index job: {}", job);
            throw new InvalidIndexJobException("Index job without document id");
        }
        String content = job.content() == null ? "" : job.content();
        log.info("Index job received: documentId={} ({} characters)", job.documentId(), content.length());
        indexer.index(new IndexedDocument(job.documentId(), job.fileName(), content, Instant.now()));
    }
}
