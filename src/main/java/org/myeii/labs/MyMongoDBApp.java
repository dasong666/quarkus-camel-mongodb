package org.myeii.labs;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.myeii.labs.service.InsertResult;
import org.myeii.labs.service.MongoService;

@Path("/mongo")
@ApplicationScoped
public class MyMongoDBApp {

    @Inject
    MongoService mongoService;

    @PUT
    @Path("/putajson")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response putJson(List<Map<String, Object>> documents,
                            @QueryParam("dbname") String dbName,
                            @QueryParam("collectionName") String collectionName,
                            @QueryParam("health") String healthCheck) {

        if (healthCheck != null) {
            return Response.ok().build();  // Simple health check returns HTTP 200
        }

        if (dbName == null || collectionName == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Database and collection name must be provided.")
                    .build();
        }

        InsertResult result = mongoService.insertDocuments(dbName, collectionName, documents);

        Map<String, Object> response = new HashMap<>();
        response.put("message", result.getMessage());
        response.put("insertedCount", result.getInsertedCount());
        response.put("insertedIds", result.getInsertedIds());

        return Response.ok(response).build();
    }

    @GET
    @Path("/holajson")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getJson(@QueryParam("dbname") String dbName, @QueryParam("collectionName") String collectionName) {
        if (dbName == null || collectionName == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Database and collection name must be provided.")
                    .build();
        }

        mongoService.streamRawAndPublish(dbName, collectionName).toCompletableFuture().join();

        return Response.ok().entity("Data processed and sent to Kafka.").build();
    }

}
