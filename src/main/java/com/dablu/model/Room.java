package com.dablu.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "room")
public class Room {
    @Transient
    public static final String SEQUENCE_NAME = "Room";

    @Id
    private Long id; 

    @NotBlank
    private Long adminId;

    @NotBlank
    private String roomName;

    private List<Long> users;

    private List<List<Double>> bill; // 2D array of numbers

    private List<Map<String, Object>> history; // flexible schema like [{}]

    private List<Payer> payerList;

    private List<ReceivedPayment> receivedPayments;

    private Boolean isSettling = false;

    public Room (String roomName, Long adminId, List<Long> users, List<List<Double>> bill) {
        this.roomName = roomName;
        this.adminId = adminId;
        this.users = users;
        this.bill = bill;
    }

    // Getters and Setters
    // ------------------
    // You can generate them using Lombok (@Data) for brevity
    // or manually

    // Nested classes
    public static class Payer {
        private Long senderId;
        private String sender;
        private Long receiverId;
        private String receiver;
        private Double amount;
        private Boolean isReceived = false;

        // Getters and Setters
    }

    public static class ReceivedPayment {
        private String paymentKey;
        private Long senderId;
        private Long receiverId;
        private Double amount;
        private String senderName;
        private String receiverName;
        private Integer markedBy;
        private Long timestamp;
        private String date;
        private String time;

        // Getters and Setters
    }

   

    // Getters and setters for Room fields
}
