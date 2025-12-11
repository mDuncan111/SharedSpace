package coms309.people;

import java.util.UUID;

/**
 * Represents a person record in the system.
 * Unlike the original example, this version uses a unique ID for each person.
 *
 * @author Maxim Duncan
 */
public class Person {

    private String id;          // Unique identifier
    private String firstName;
    private String lastName;
    private String city;
    private String phoneNumber;

    public Person() {
        // Generate a random unique ID whenever a new person is created
        this.id = UUID.randomUUID().toString();
    }

    public Person(String firstName, String lastName, String city, String phoneNumber) {
        this.id = UUID.randomUUID().toString();
        this.firstName = firstName;
        this.lastName = lastName;
        this.city = city;
        this.phoneNumber = phoneNumber;
    }

    // Getters and setters
    public String getId() {
        return id;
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

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    // Additional functionality
    public String getFullName() {
        return this.firstName + " " + this.lastName;
    }

    @Override
    public String toString() {
        return "[ID: " + id + "] " + getFullName() + " | City: " + city + " | Phone: " + phoneNumber;
    }
}

