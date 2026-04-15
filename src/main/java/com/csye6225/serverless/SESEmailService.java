package com.csye6225.serverless;

import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

public class SESEmailService {
    private final SesClient sesClient;
    private final String sesFromEmail;
    private final String domainName;

    public SESEmailService(String sesFromEmail, String domainName) {
        this.sesFromEmail = sesFromEmail;
        this.domainName = domainName;
        this.sesClient = SesClient.builder().build();
    }

    /**
     * Send verification email via AWS SES
     */
    public boolean sendVerificationEmail(VerificationEmailModel emailData) {
        try {
            String verificationUrl = String.format(
                    "http://%s/v1/user/validateEmail?email=%s&token=%s",
                    domainName,
                    emailData.getEmail(),
                    emailData.getToken()
            );

            String subject = "Verify your email address";
            String htmlBody = buildHtmlBody(emailData.getFirstName(), emailData.getLastName(), verificationUrl);
            String textBody = buildTextBody(emailData.getFirstName(), emailData.getLastName(), verificationUrl);

            SendEmailRequest request = SendEmailRequest.builder()
                    .source(sesFromEmail)
                    .destination(Destination.builder()
                            .toAddresses(emailData.getEmail())
                            .build())
                    .message(Message.builder()
                            .subject(Content.builder().data(subject).build())
                            .body(Body.builder()
                                    .html(Content.builder().data(htmlBody).build())
                                    .text(Content.builder().data(textBody).build())
                                    .build())
                            .build())
                    .build();

            SendEmailResponse result = sesClient.sendEmail(request);
            System.out.println("Email sent successfully to: " + emailData.getEmail() + 
                    " | MessageId: " + result.messageId());
            return true;

        } catch (SesException e) {
            System.err.println("SES error sending email to " + emailData.getEmail() + ": " + e.getMessage());
            e.printStackTrace();
            return false;  // Don't throw - allow Lambda to continue
        } catch (Exception e) {
            System.err.println("Unexpected error sending email to " + emailData.getEmail() + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private String buildHtmlBody(String firstName, String lastName, String verificationUrl) {
        return String.format("""
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <style>
                        body { font-family: Arial, sans-serif; background-color: #f5f5f5; margin: 0; padding: 0; }
                        .container { max-width: 600px; margin: 20px auto; background-color: white; padding: 30px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }
                        .header { color: #333; text-align: center; padding-bottom: 20px; border-bottom: 2px solid #007bff; }
                        .header h2 { margin: 0; }
                        .content { padding: 20px 0; color: #555; line-height: 1.6; }
                        .content p { margin: 10px 0; }
                        .button { display: inline-block; background-color: #007bff; color: white; padding: 12px 25px; text-decoration: none; border-radius: 5px; margin: 20px 0; font-weight: bold; }
                        .button:hover { background-color: #0056b3; }
                        .warning { background-color: #fff3cd; border: 1px solid #ffc107; padding: 10px; border-radius: 4px; margin: 15px 0; }
                        .footer { text-align: center; padding-top: 20px; border-top: 1px solid #ddd; font-size: 12px; color: #999; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h2>Email Verification Required</h2>
                        </div>
                        <div class="content">
                            <p>Hi %s %s,</p>
                            <p>Thank you for registering with CSYE6225! Welcome! To complete your registration and activate your account, please verify your email address by clicking the button below.</p>
                            <center>
                                <a href="%s" class="button">Verify Email Address</a>
                            </center>
                            <div class="warning">
                                <strong>⏰ Important:</strong> Th1is verification link expires in <strong>1 minute</strong>. If you don't verify within this time, you'll need to register again.
                            </div>
                            <p>If you didn't create this account, you can safely ignore this email.</p>
                        </div>
                        <div class="footer">
                            <p>&copy; 2026 CSYE6225. All rights reserved.</p>
                        </div>
                    </div>
                </body>
                </html>
                """, firstName, lastName, verificationUrl);
    }

    private String buildTextBody(String firstName, String lastName, String verificationUrl) {
        return String.format("""
                Email Verification Required
                
                Hi %s %s,
                
                Thank you for registering with CSYE6225! Welcome! To complete your registration and activate your account, please verify your email address using the link below.
                
                Verification Link:
                %s
                
                ⏰ IMPORTANT: This verification link expires in 1 minute. If you don't verify within this time, you'll need to register again.
                
                If you didn't create this account, you can safely ignore this email.
                
                ---
                CSYE6225 Team
                © 2026. All rights reserved.
                """, firstName, lastName, verificationUrl);
    }

    public void close() {
        if (sesClient != null) {
            sesClient.close();
        }
    }
}
