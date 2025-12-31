package org.myeii.labs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mongodb.Block;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

@ExtendWith(MockitoExtension.class)
class MongoServiceTest {

    @Mock
    MongoClient mongoClient;

    @Mock
    MongoDatabase mongoDatabase;

    @Mock
    MongoCollection<Document> mongoCollection;

    @Mock
    MessagingService messagingService;

    @InjectMocks
    MongoService mongoService;

    @BeforeEach
    void setUp() {
        when(mongoClient.getDatabase("db")).thenReturn(mongoDatabase);
        when(mongoDatabase.getCollection("col")).thenReturn(mongoCollection);
    }

    @Test
    void insertDocumentsInsertsSingleDocument() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("field", "value");

        InsertResult result = mongoService.insertDocuments("db", "col", List.of(payload));

        verify(mongoCollection, times(1)).insertOne(any(Document.class));
        assertEquals(1, result.getInsertedCount());
        assertEquals(1, result.getInsertedIds().size());
        assertEquals("Data inserted successfully into db.col", result.getMessage());
    }

    @Test
    void streamRawAndPublishSendsMessages() {
        Document docWithRaw = new Document("Raw", "to-send");
        Document docWithoutRaw = new Document("Other", "value");

        FindIterable<Document> iterable = createIterable(docWithRaw, docWithoutRaw);
        when(mongoCollection.find()).thenReturn(iterable);
        when(messagingService.send(any(Map.class))).thenReturn(CompletableFuture.completedFuture(null));

        int processed = mongoService.streamRawAndPublish("db", "col").toCompletableFuture().join();

        assertEquals(1, processed);
        verify(messagingService, times(1)).send(eq(Map.of("In-Progress", "to-send")));
    }

    private FindIterable<Document> createIterable(Document... docs) {
        @SuppressWarnings("unchecked")
        FindIterable<Document> iterable = (FindIterable<Document>) org.mockito.Mockito.mock(FindIterable.class);
        doAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Block<Document> block = (Block<Document>) invocation.getArgument(0);
            for (Document doc : docs) {
                block.apply(doc);
            }
            return null;
        }).when(iterable).forEach(any());
        return iterable;
    }
}
