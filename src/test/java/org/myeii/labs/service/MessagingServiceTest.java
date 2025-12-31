package org.myeii.labs.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.eclipse.microprofile.reactive.messaging.Emitter;

@ExtendWith(MockitoExtension.class)
class MessagingServiceTest {

    @Mock
    Emitter<Map<String, String>> emitter;

    @InjectMocks
    MessagingService messagingService;

    @Test
    void sendDelegatesToEmitter() {
        when(emitter.send(anyMap())).thenReturn(CompletableFuture.completedFuture(null));

        Map<String, String> payload = Map.of("test", "payload");

        CompletableFuture<Void> result = messagingService.send(payload).toCompletableFuture();

        assertNotNull(result);
        verify(emitter, times(1)).send(payload);
    }
}
