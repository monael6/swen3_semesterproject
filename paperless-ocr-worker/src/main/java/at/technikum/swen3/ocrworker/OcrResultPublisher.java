package at.technikum.swen3.ocrworker;

public interface OcrResultPublisher {
    void publish(IndexJobMessage message);
}
