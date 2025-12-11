package coms309.sharedspace.dto;

public class NotificationSettingsDTO {
    private String email;
    private boolean notifyChores;
    private boolean notifyGroceries;
    private boolean notifyMaintenance;
    private boolean enableEmailNotifications;

    public NotificationSettingsDTO() {}

    public NotificationSettingsDTO(String email, boolean notifyChores, boolean notifyGroceries, boolean notifyMaintenance) {
        this.email = email;
        this.notifyChores = notifyChores;
        this.notifyGroceries = notifyGroceries;
        this.notifyMaintenance = notifyMaintenance;
        this.enableEmailNotifications = false;
    }

    public NotificationSettingsDTO(String email, boolean notifyChores, boolean notifyGroceries, boolean notifyMaintenance, boolean enableEmailNotifications) {
        this.email = email;
        this.notifyChores = notifyChores;
        this.notifyGroceries = notifyGroceries;
        this.notifyMaintenance = notifyMaintenance;
        this.enableEmailNotifications = enableEmailNotifications;
    }

    // Getters and Setters
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    @Override
    public String toString() {
        return "NotificationSettingsDTO{" +
                "email='" + email + '\'' +
                ", notifyChores=" + notifyChores +
                ", notifyGroceries=" + notifyGroceries +
                ", notifyMaintenance=" + notifyMaintenance +
                '}';
    }
}

