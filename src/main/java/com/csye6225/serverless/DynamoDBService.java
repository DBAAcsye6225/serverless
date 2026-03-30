package com.csye6225.serverless;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.HashMap;
import java.util.Map;

public class DynamoDBService {
    private final DynamoDbClient dynamoDbClient;
    private final String tableName;
    private static final long FIVE_MINUTES_SECONDS = 300;

    public DynamoDBService(String tableName) {
        this.tableName = tableName;
        this.dynamoDbClient = DynamoDbClient.builder().build();
    }

    /**
     * Check if email was already sent within the last 5 minutes (prevent rapid re-sends)
     */
    public boolean hasEmailBeenSent(String email) {
        try {
            long currentTimeSeconds = System.currentTimeMillis() / 1000;
            long fiveMinutesAgoSeconds = currentTimeSeconds - FIVE_MINUTES_SECONDS;

            QueryRequest queryRequest = QueryRequest.builder()
                    .tableName(tableName)
                    .keyConditionExpression("email = :email")
                    .expressionAttributeValues(Map.of(
                            ":email", AttributeValue.builder().s(email).build()
                    ))
                    .build();

            QueryResponse queryResponse = dynamoDbClient.query(queryRequest);

            if (queryResponse.items().isEmpty()) {
                System.out.println("No previous email record found for: " + email);
                return false;
            }

            // Check if the most recent send was within the last 5 minutes
            Map<String, AttributeValue> item = queryResponse.items().get(0);
            AttributeValue sentAtValue = item.get("sentAt");

            if (sentAtValue == null) {
                System.out.println("No sentAt timestamp found in record for: " + email);
                return false;
            }

            long sentAtSeconds = Long.parseLong(sentAtValue.n());

            if (sentAtSeconds > fiveMinutesAgoSeconds) {
                System.out.println("Email was sent recently for: " + email + " (within last 5 minutes). Skipping.");
                return true;
            } else {
                System.out.println("Email was sent for: " + email + " but more than 5 minutes ago. Allowing retry.");
                return false;
            }

        } catch (DynamoDbException e) {
            System.err.println("DynamoDB query error for email " + email + ": " + e.getMessage());
            e.printStackTrace();
            return false;  // On error, allow send to proceed
        }
    }

    /**
     * Record that an email was sent
     */
    public void recordEmailSent(String email, String token) {
        try {
            long currentTimeSeconds = System.currentTimeMillis() / 1000;
            long ttlSeconds = currentTimeSeconds + (24 * 60 * 60);  // 24 hours for auto-cleanup

            Map<String, AttributeValue> item = new HashMap<>();
            item.put("email", AttributeValue.builder().s(email).build());
            item.put("sentAt", AttributeValue.builder().n(String.valueOf(currentTimeSeconds)).build());
            item.put("token", AttributeValue.builder().s(token).build());
            item.put("ttl", AttributeValue.builder().n(String.valueOf(ttlSeconds)).build());

            PutItemRequest putItemRequest = PutItemRequest.builder()
                    .tableName(tableName)
                    .item(item)
                    .build();

            dynamoDbClient.putItem(putItemRequest);
            System.out.println("Recorded email sent for: " + email + " with TTL: " + ttlSeconds);

        } catch (DynamoDbException e) {
            System.err.println("DynamoDB put error for email " + email + ": " + e.getMessage());
            e.printStackTrace();
            // Don't throw - email already sent, don't fail the Lambda
        }
    }

    public void close() {
        if (dynamoDbClient != null) {
            dynamoDbClient.close();
        }
    }
}
