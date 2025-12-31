package org.myeii.labs.service;

import java.util.List;

import org.bson.types.ObjectId;

public class InsertResult {
    private final String message;
    private final int insertedCount;
    private final List<ObjectId> insertedIds;

    public InsertResult(String message, int insertedCount, List<ObjectId> insertedIds) {
        this.message = message;
        this.insertedCount = insertedCount;
        this.insertedIds = insertedIds;
    }

    public String getMessage() {
        return message;
    }

    public int getInsertedCount() {
        return insertedCount;
    }

    public List<ObjectId> getInsertedIds() {
        return insertedIds;
    }
}
