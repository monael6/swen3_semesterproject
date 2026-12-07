package at.technikum.swen3.indexingworker;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;

/** The message cannot be processed (e.g. no document id). It is rejected and not requeued. */
public class InvalidIndexJobException extends AmqpRejectAndDontRequeueException {
    public InvalidIndexJobException(String message) { super(message); }
}
