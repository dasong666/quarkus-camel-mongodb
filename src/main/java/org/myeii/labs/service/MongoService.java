package org.myeii.labs.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.jboss.logging.Logger;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

@ApplicationScoped
public class MongoService {

    private static final Logger LOG = Logger.getLogger(MongoService.class);

    @Inject
    MongoClient mongoClient;

    @Inject
    MessagingService messagingService;

    public InsertResult insertDocuments(String dbName, String collectionName, List<Map<String, Object>> documents) {
        MongoCollection<Document> collection = getCollection(dbName, collectionName);
        List<ObjectId> insertedIds = new ArrayList<>();

        if (documents.size() == 1) {
            Document doc = prepareDocument(documents.get(0));
            collection.insertOne(doc);
            insertedIds.add(doc.getObjectId("_id"));
        } else {
            List<Document> docs = documents.stream().map(this::prepareDocument).collect(Collectors.toList());
            collection.insertMany(docs);
            docs.forEach(d -> insertedIds.add(d.getObjectId("_id")));
        }

        String message = "Data inserted successfully into " + dbName + "." + collectionName;
        return new InsertResult(message, insertedIds.size(), insertedIds);
    }

    public CompletionStage<Integer> streamRawAndPublish(String dbName, String collectionName) {
        MongoCollection<Document> collection = getCollection(dbName, collectionName);
        FindIterable<Document> documents = collection.find();

        List<CompletionStage<Void>> sends = new ArrayList<>();
        AtomicInteger processed = new AtomicInteger();

        documents.forEach(doc -> {
            String value = doc.getString("Raw");
            if (value != null) {
                Map<String, String> newDoc = new HashMap<>();
                newDoc.put("In-Progress", value);
                sends.add(messagingService.send(newDoc));
                processed.incrementAndGet();
            }
        });

        if (sends.isEmpty()) {
            return CompletableFuture.completedFuture(0);
        }

        CompletableFuture<Integer> result = new CompletableFuture<>();
        AtomicInteger remaining = new AtomicInteger(sends.size());

        sends.forEach(stage -> stage.whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                result.completeExceptionally(throwable);
                return;
            }
            if (remaining.decrementAndGet() == 0 && !result.isDone()) {
                result.complete(processed.get());
            }
        }));

        return result;
    }

    private MongoCollection<Document> getCollection(String dbName, String collectionName) {
        MongoDatabase database = mongoClient.getDatabase(dbName);
        return database.getCollection(collectionName);
    }

    private Document prepareDocument(Map<String, Object> data) {
        Document document = new Document(data);
        document.putIfAbsent("_id", new ObjectId());
        LOG.debugf("Preparing document for insertion: %s", document.toJson());
        return document;
    }
}
