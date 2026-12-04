package org.example.dto.request;

public class PendingRegistration {

    private String firstName;
    private String email;
    private String password;

    public PendingRegistration() {
    }

    public PendingRegistration(String firstName, String email, String password) {
        this.firstName = firstName;
        this.email = email;
        this.password = password;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}