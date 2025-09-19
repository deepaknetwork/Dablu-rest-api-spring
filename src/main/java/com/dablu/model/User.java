package com.dablu.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "User")
public class User {

    @Transient
    public static final String SEQUENCE_NAME = "User";

    @Id
    private long id;  // corresponds to userId in mongoose schema

    @NotBlank
    private String username;  // corresponds to username

    @NotBlank
    @Indexed(unique = true)
    private String email;

    private String password;

    @Indexed(unique = true, sparse = true)
    private String googleId;

    private String avatar;

    private ExternalWallet externalWallet;

    // Embedded class for externalWallet
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExternalWallet {
        private String endpoint;
        private String apiKey;
        private Boolean syncEnabled = true;
    }

    // Constructors for convenience
    public User(String username, String email) {
        this.username = username;
        this.email = email;
    }

    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }
}
