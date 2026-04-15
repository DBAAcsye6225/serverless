package com.csye6225.serverless;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SNSEvent;

public class EmailVerificationHandler implements RequestHandler<SNSEvent, String> {

    @Override
    public String handleRequest(SNSEvent event, Context context) {
        System.out.println("Lambda handler invoked with " + event.getRecords().size() + " SNS records");

        // Initialize services
        String dynamoTableName = System.getenv("DYNAMODB_TABLE_NAME");
        String sesFromEmail = System.getenv("SES_SENDER_EMAIL");
        String domainName = System.getenv("DOMAIN_NAME");

        if (dynamoTableName == null || dynamoTableName.isEmpty()) {
            System.err.println("ERROR: DYNAMODB_TABLE_NAME environment variable not set");
            return "FAILED: Missing DYNAMODB_TABLE_NAME";
        }
        if (sesFromEmail == null || sesFromEmail.isEmpty()) {
            System.err.println("ERROR: SES_SENDER_EMAIL environment variable not set");
            return "FAILED: Missing SES_SENDER_EMAIL";
        }
        if (domainName == null || domainName.isEmpty()) {
            System.err.println("ERROR: DOMAIN_NAME environment variable not set");
            return "FAILED: Missing DOMAIN_NAME";
        }

        DynamoDBService dynamoDBService = new DynamoDBService(dynamoTableName);
        SESEmailService sesEmailService = new SESEmailService(sesFromEmail, domainName);

        try {
            for (SNSEvent.SNSRecord record : event.getRecords()) {
                try {
                    String snsMessage = record.getSNS().getMessage();
                    System.out.println("Processing SNS message v2: " + snsMessage);

                    // Parse SNS message to VerificationEmailModel
                    VerificationEmailModel emailData = VerificationEmailModel.fromJson(snsMessage);
                    System.out.println("Parsed email data: " + emailData);

                    // Check if email was already sent (deduplication)
                    if (dynamoDBService.hasEmailBeenSent(emailData.getEmail())) {
                        System.out.println("SKIPPED: Email duplicate for " + emailData.getEmail() + 
                                ". Already sent within last 5 minutes.");
                        continue;
                    }

                    // Record before send to prevent repeated retries for the same email.
                    dynamoDBService.recordEmailSent(emailData.getEmail(), emailData.getToken());
                    System.out.println("Recorded email in DynamoDB before SES send for: " + emailData.getEmail());

                    // Send verification email
                    boolean emailSent = sesEmailService.sendVerificationEmail(emailData);

                    if (emailSent) {
                        System.out.println("SUCCESS: Email verification sent to " + emailData.getEmail());
                    } else {
                        System.err.println("FAILED: Could not send email to " + emailData.getEmail());
                    }

                } catch (com.google.gson.JsonSyntaxException e) {
                    System.err.println("ERROR: Invalid JSON in SNS message: " + e.getMessage());
                    e.printStackTrace();
                } catch (Exception e) {
                    System.err.println("ERROR: Unexpected error processing SNS record: " + e.getMessage());
                    e.printStackTrace();
                }
            }

            return "Processing complete";

        } finally {
            // Clean up resources
            dynamoDBService.close();
            sesEmailService.close();
        }
    }
}
