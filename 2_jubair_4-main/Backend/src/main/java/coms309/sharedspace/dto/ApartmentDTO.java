package coms309.sharedspace.dto;

import java.util.List;

public class ApartmentDTO {
    private Long id;
    private String apartmentNumber;
    private Integer floor;
    private UserDTO residentAssistant;
    private List<UserDTO> roommates;

    public ApartmentDTO() {}

    public ApartmentDTO(Long id, String apartmentNumber, Integer floor) {
        this.id = id;
        this.apartmentNumber = apartmentNumber;
        this.floor = floor;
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

    public Integer getFloor() {
        return floor;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public UserDTO getResidentAssistant() {
        return residentAssistant;
    }

    public void setResidentAssistant(UserDTO residentAssistant) {
        this.residentAssistant = residentAssistant;
    }

    public List<UserDTO> getRoommates() {
        return roommates;
    }

    public void setRoommates(List<UserDTO> roommates) {
        this.roommates = roommates;
    }

    @Override
    public String toString() {
        return "ApartmentDTO{" +
                "id=" + id +
                ", apartmentNumber='" + apartmentNumber + '\'' +
                ", floor=" + floor +
                ", residentAssistant=" + residentAssistant +
                ", roommates=" + roommates +
                '}';
    }
}
