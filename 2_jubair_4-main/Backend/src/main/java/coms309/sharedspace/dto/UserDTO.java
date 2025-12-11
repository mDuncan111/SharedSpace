package coms309.sharedspace.dto;

public class UserDTO {
    private Long id;
    private String email;
    private String name;
    private String role;
    private boolean notifyChores;
    private boolean notifyGroceries;
    private boolean notifyMaintenance;

    public UserDTO() {}

    public UserDTO(Long id, String email, String name, String role) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.role = role;
        this.notifyChores = true;
        this.notifyGroceries = true;
        this.notifyMaintenance = true;
    }

    public UserDTO(Long id, String email, String name, String role, boolean notifyChores, boolean notifyGroceries, boolean notifyMaintenance) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.role = role;
        this.notifyChores = notifyChores;
        this.notifyGroceries = notifyGroceries;
        this.notifyMaintenance = notifyMaintenance;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    @Override
    public String toString() {
        return "UserDTO{" +
                "id=" + id +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", role='" + role + '\'' +
                ", notifyChores=" + notifyChores +
                ", notifyGroceries=" + notifyGroceries +
                ", notifyMaintenance=" + notifyMaintenance +
                '}';
    }
}
