package coms309.sharedspace.dto;

import java.math.BigDecimal;
import java.util.List;

public class CreateBillRequest {

    private String billName;
    private Long apartmentId;
    private List<BillItemDTO> items;
    private List<Long> participantIds;

    public CreateBillRequest() {}

    public CreateBillRequest(String billName, Long apartmentId, List<BillItemDTO> items, List<Long> participantIds) {
        this.billName = billName;
        this.apartmentId = apartmentId;
        this.items = items;
        this.participantIds = participantIds;
    }

    // Getters and Setters
    public String getBillName() {
        return billName;
    }

    public void setBillName(String billName) {
        this.billName = billName;
    }

    public Long getApartmentId() {
        return apartmentId;
    }

    public void setApartmentId(Long apartmentId) {
        this.apartmentId = apartmentId;
    }

    public List<BillItemDTO> getItems() {
        return items;
    }

    public void setItems(List<BillItemDTO> items) {
        this.items = items;
    }

    public List<Long> getParticipantIds() {
        return participantIds;
    }

    public void setParticipantIds(List<Long> participantIds) {
        this.participantIds = participantIds;
    }

    // Inner DTO for bill items
    public static class BillItemDTO {
        private String itemName;
        private BigDecimal itemPrice;
        private Integer quantity;

        public BillItemDTO() {}

        public BillItemDTO(String itemName, BigDecimal itemPrice, Integer quantity) {
            this.itemName = itemName;
            this.itemPrice = itemPrice;
            this.quantity = quantity;
        }

        public String getItemName() {
            return itemName;
        }

        public void setItemName(String itemName) {
            this.itemName = itemName;
        }

        public BigDecimal getItemPrice() {
            return itemPrice;
        }

        public void setItemPrice(BigDecimal itemPrice) {
            this.itemPrice = itemPrice;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }
}