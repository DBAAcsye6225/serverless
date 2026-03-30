# Email Verification Lambda Function

A Java-based AWS Lambda function for CSYE6225 email verification workflow. Triggered by SNS when a new user registers, sends verification email via AWS SES, and prevents duplicate sends using DynamoDB.

## Overview

This Lambda function implements the email verification step in the CSYE6225 web application:

1. **SNS Trigger**: Receives registration event with user details and verification token
2. **Deduplication**: Checks DynamoDB to prevent sending multiple emails within 5 minutes
3. **Email Sending**: Sends verification email via AWS SES with HTML and plain text versions
4. **Tracking**: Records sent emails in DynamoDB with 24-hour auto-cleanup (TTL)

## Features

- ✅ Java 21 with AWS Lambda runtime
- ✅ SNS event processing
- ✅ SES email sending (HTML + text)
- ✅ DynamoDB deduplication (prevents resends within 5 minutes)
- ✅ Automatic cleanup with DynamoDB TTL
- ✅ Comprehensive error handling and CloudWatch logging
- ✅ Maven fat JAR packaging with all dependencies

## Prerequisites

- **Java 21** or later
- **Maven 3.8+**
- **AWS CLI** configured with appropriate credentials
- **AWS Account** with SES, SNS, DynamoDB, and Lambda services enabled

## Environment Variables

The Lambda function requires these environment variables (set by Terraform):

| Variable | Example | Description |
|----------|---------|-------------|
| `DYNAMODB_TABLE_NAME` | `csye6225-vpc-demo-email-verification-log` | DynamoDB table for tracking sent emails |
| `SES_SENDER_EMAIL` | `noreply@demo.dbaa.me` | Sender email address (must be verified in SES) |
| `DOMAIN_NAME` | `demo.dbaa.me` | Domain name for building verification links |

## Build

```bash
# Clone or navigate to the serverless directory
cd ~/serverless

# Build the fat JAR
mvn clean package
```

The compiled JAR will be located at:
```
target/serverless-1.0-SNAPSHOT.jar
```

## Project Structure

```
src/main/java/com/csye6225/serverless/
├── EmailVerificationHandler.java      # Lambda entry point (SNS handler)
├── VerificationEmailModel.java        # POJO for user/token data
├── SESEmailService.java               # AWS SES email sending
└── DynamoDBService.java               # DynamoDB deduplication logic
```

## Local Testing

### Build and Test

```bash
mvn clean package -DskipTests
```

### Compile Check

```bash
mvn clean compile
```

## Deployment

This Lambda function is deployed via Terraform. See `../../tf-infra/aws/main.tf` for infrastructure setup.

### Manual Deployment (if needed)

```bash
# Build the JAR
mvn clean package

# Upload to Lambda
aws lambda update-function-code \
  --function-name csye6225-vpc-demo-email-verification \
  --zip-file fileb://target/serverless-1.0-SNAPSHOT.jar
```

## DynamoDB Table Schema

The table (created by Terraform) has this structure:

```
Partition Key: email (String)
Attributes:
  - sentAt: Number (epoch seconds)
  - token: String (verification token)
  - ttl: Number (epoch seconds; auto-deletes after 24 hours)
```

## Handler Details

### Class: `EmailVerificationHandler`

Implements `RequestHandler<SNSEvent, String>` for AWS Lambda:

- **Trigger**: SNS event when user registers
- **Input**: SNS message with user details and verification token (JSON)
- **Processing**:
  1. Parse and validate environment variables
  2. Initialize DynamoDB and SES services
  3. For each SNS record:
     - Parse JSON to VerificationEmailModel
     - Check if email was recently sent (dedup check)
     - Send verification email if not duplicate
     - Record send event in DynamoDB
4. **Output**: "Processing complete" or error message
- **Logging**: All steps logged to CloudWatch via stdout/stderr

## Email Verification Flow

1. User registers via `POST /v1/user` in the webapp
2. Webapp creates verification token and publishes SNS message
3. Lambda receives SNS event and sends verification email
4. Email contains verification link: `http://<domain>/v1/user/validateEmail?email=<email>&token=<token>`
5. User clicks link to verify email
6. Webapp validates token and marks user as verified

## Error Handling

- **Missing env vars**: Lambda returns error, doesn't crash
- **SES failure**: Logged to CloudWatch, email skipping continues
- **DynamoDB failure**: Logged but doesn't fail email send (email already sent)
- **Invalid JSON**: Logged, single record skipped, processing continues

## CloudWatch Logs

All Lambda executions are logged to:
```
/aws/lambda/csye6225-vpc-demo-email-verification
```

Example log output:
```
Lambda handler invoked with 1 SNS records
Processing SNS message: {...}
Parsed email data: VerificationEmailModel{...}
No previous email record found for: user@example.com
Email sent successfully to: user@example.com | MessageId: 123abc...
Recorded email sent for: user@example.com with TTL: 1234567890
SUCCESS: Email verification sent to user@example.com
Processing complete
```

## Testing Considerations

### Unit Tests
- Mock SNSEvent
- Mock VerificationEmailModel
- Test deduplication logic
- Test email building

### Integration Tests
- Deploy to AWS Lambda
- Send test SNS message
- Verify SES email delivery
- Check DynamoDB record creation

## License

© 2026 CSYE6225. All rights reserved.
