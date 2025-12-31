package org.myeii.labs.service;

import java.util.Map;
import java.util.concurrent.CompletionStage;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

@ApplicationScoped
public class MessagingService {

    private static final Logger LOG = Logger.getLogger(MessagingService.class);

    @Inject
    @Channel("orders-out")
    Emitter<Map<String, String>> ordersOutEmitter;

    public CompletionStage<Void> send(Map<String, String> payload) {
        LOG.debugf("Sending payload to Kafka: %s", payload);
        CompletionStage<Void> stage = ordersOutEmitter.send(payload);
        stage.whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                LOG.errorf(throwable, "Failed to send payload to Kafka: %s", payload);
            } else {
                LOG.infof("Payload sent to Kafka: %s", payload);
            }
        });
        return stage;
    }
}
