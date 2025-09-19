package com.dablu.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;


@Document(collection = "Otp")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Otp {
    @Id
    private String id;
    private String email;
    private String otp;
    private LocalDateTime expiryTime;

    public Otp(String email, String otp, LocalDateTime expiryTime) {
        this.email = email;
        this.otp = otp;
        this.expiryTime = expiryTime;
    }
}
