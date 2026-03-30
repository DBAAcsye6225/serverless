package com.csye6225.serverless;

import com.google.gson.Gson;

public class VerificationEmailModel {
    private String email;
    private String firstName;
    private String lastName;
    private String token;
    private String tokenExpiry;

    public VerificationEmailModel() {}

    public VerificationEmailModel(String email, String firstName, String lastName, String token, String tokenExpiry) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.token = token;
        this.tokenExpiry = tokenExpiry;
    }

    public static VerificationEmailModel fromJson(String json) {
        Gson gson = new Gson();
        return gson.fromJson(json, VerificationEmailModel.class);
    }

    // Getters and Setters
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenExpiry() {
        return tokenExpiry;
    }

    public void setTokenExpiry(String tokenExpiry) {
        this.tokenExpiry = tokenExpiry;
    }

    @Override
    public String toString() {
        return "VerificationEmailModel{" +
                "email='" + email + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", token='" + token + '\'' +
                ", tokenExpiry='" + tokenExpiry + '\'' +
                '}';
    }
}
