package coms309.sharedspace.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "apartments")
public class Apartment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String apartmentNumber;

    // TODO: Add building relationship when Building entity is created
    // @ManyToOne
    // @JoinColumn(name = "building_id")
    // private Building building;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resident_assistant_id")
    private User residentAssistant;

    @JsonIgnore
    @OneToMany(mappedBy = "apartment")
    private List<User> roommates = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MaintenanceRequest> maintenanceRequests = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CalendarEvent> calendarEvents = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Chore> chores = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Grocery> groceries = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Notification> notifications = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Recipe> recipes = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GroceryBill> groceryBills = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AnnouncementApartment> announcementLinks = new ArrayList<>();

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_on_duty_ra_id")
    private User currentOnDutyRA;

    @JsonIgnore
    @OneToMany(mappedBy = "apartment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Package> packages = new ArrayList<>();

    // Default constructor
    public Apartment() {
    }

    // Constructor with basic fields
    public Apartment(String apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartmentNumber(String apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }

    public List<Package> getPackages() {
        return packages;
    }

    public void setPackages(List<Package> packages) {
        this.packages = packages;
    }

    public List<User> getRoommates() {
        return roommates;
    }

    public void setRoommates(List<User> roommates) {
        this.roommates = roommates;
    }

    public User getResidentAssistant() {
        return residentAssistant;
    }

    public void setResidentAssistant(User residentAssistant) {
        this.residentAssistant = residentAssistant;
    }

    public List<MaintenanceRequest> getMaintenanceRequests() {
        return maintenanceRequests;
    }

    public void setMaintenanceRequests(List<MaintenanceRequest> maintenanceRequests) {
        this.maintenanceRequests = maintenanceRequests;
    }

    public List<CalendarEvent> getCalendarEvents() {
        return calendarEvents;
    }

    public void setCalendarEvents(List<CalendarEvent> calendarEvents) {
        this.calendarEvents = calendarEvents;
    }

    public List<Chore> getChores() {
        return chores;
    }

    public void setChores(List<Chore> chores) {
        this.chores = chores;
    }

    public List<Grocery> getGroceries() {
        return groceries;
    }

    public void setGroceries(List<Grocery> groceries) {
        this.groceries = groceries;
    }

    public List<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(List<Notification> notifications) {
        this.notifications = notifications;
    }

    public List<Recipe> getRecipes() {
        return recipes;
    }

    public void setRecipes(List<Recipe> recipes) {
        this.recipes = recipes;
    }

    public List<GroceryBill> getGroceryBills() {
        return groceryBills;
    }

    public void setGroceryBills(List<GroceryBill> groceryBills) {
        this.groceryBills = groceryBills;
    }

    public List<AnnouncementApartment> getAnnouncementLinks() {
        return announcementLinks;
    }

    public void setAnnouncementLinks(List<AnnouncementApartment> announcementLinks) {
        this.announcementLinks = announcementLinks;
    }

    public User getCurrentOnDutyRA() {
        return currentOnDutyRA;
    }

    public void setCurrentOnDutyRA(User currentOnDutyRA) {
        this.currentOnDutyRA = currentOnDutyRA;
    }

    // Helper methods for managing roommates
    public void addRoommate(User user) {
        this.roommates.add(user);
        user.setApartment(this);
    }

    public void removeRoommate(User user) {
        this.roommates.remove(user);
        user.setApartment(null);
    }
}