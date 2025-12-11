package coms309.sharedspace.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String password;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String role;

    @JsonIgnore
    @OneToMany(mappedBy = "residentAssistant")
    private List<Apartment> apartmentsAsRA = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "createdBy", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MaintenanceRequest> maintenanceRequests = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "addedBy")
    private List<Chore> addedChores = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "addedBy")
    private List<Grocery> groceries = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "recipient")
    private List<Notification> notifications = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "createdBy", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Announcement> createdAnnouncements = new ArrayList<>();

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    @JsonIgnore
    @OneToMany(mappedBy = "ra", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RAOnDuty> onDutyAssignments = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CommunityBoard> communityBoardPosts = new ArrayList<>();

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private boolean notifyChores = true;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private boolean notifyGroceries = true;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private boolean notifyMaintenance = true;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean enableEmailNotifications = false;

    // Default constructor
    public User() {
        // Explicitly set notification preferences to true by default
        this.notifyChores = true;
        this.notifyGroceries = true;
        this.notifyMaintenance = true;
        this.enableEmailNotifications = false;
    }

    public User(String email, String password) {
        this(); // Call default constructor to set notification preferences
        this.email = email;
        this.password = password;
    }

    // Constructor with all fields
    public User(String email, String password, String name, String role) {
        this(); // Call default constructor to set notification preferences
        this.email = email;
        this.password = password;
        this.name = name;
        this.role = role;
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public List<Apartment> getApartmentsAsRA() {
        return apartmentsAsRA;
    }

    public void setApartmentsAsRA(List<Apartment> apartmentsAsRA) {
        this.apartmentsAsRA = apartmentsAsRA;
    }

    public List<MaintenanceRequest> getMaintenanceRequests() {
        return maintenanceRequests;
    }

    public void setMaintenanceRequests(List<MaintenanceRequest> maintenanceRequests) {
        this.maintenanceRequests = maintenanceRequests;
    }

    public List<Chore> getAddedChores() {
        return addedChores;
    }

    public void setAddedChores(List<Chore> addedChores) {
        this.addedChores = addedChores;
    }

    public List<Grocery> getGroceries() {
        return groceries;
    }

    public void setGroceries(List<Grocery> groceries) {
        this.groceries = groceries;
    }

    public List<Announcement> getCreatedAnnouncements() {
        return createdAnnouncements;
    }

    public void setCreatedAnnouncements(List<Announcement> createdAnnouncements) {
        this.createdAnnouncements = createdAnnouncements;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public void setApartment(Apartment apartment) {
        this.apartment = apartment;
    }

    public boolean isNotifyChores() {
        return notifyChores;
    }

    public void setNotifyChores(boolean notifyChores) {
        this.notifyChores = notifyChores;
    }

    public boolean isNotifyGroceries() {
        return notifyGroceries;
    }

    public void setNotifyGroceries(boolean notifyGroceries) {
        this.notifyGroceries = notifyGroceries;
    }

    public boolean isNotifyMaintenance() {
        return notifyMaintenance;
    }

    public void setNotifyMaintenance(boolean notifyMaintenance) {
        this.notifyMaintenance = notifyMaintenance;
    }

    public boolean isEnableEmailNotifications() {
        return enableEmailNotifications;
    }

    public void setEnableEmailNotifications(boolean enableEmailNotifications) {
        this.enableEmailNotifications = enableEmailNotifications;
    }

    public List<RAOnDuty> getOnDutyAssignments() {
        return onDutyAssignments;
    }

    public void setOnDutyAssignments(List<RAOnDuty> onDutyAssignments) {
        this.onDutyAssignments = onDutyAssignments;
    }

    public List<CommunityBoard> getCommunityBoardPosts() {
        return communityBoardPosts;
    }

    public void setCommunityBoardPosts(List<CommunityBoard> communityBoardPosts) {
        this.communityBoardPosts = communityBoardPosts;
    }
}
