package net.workBridge.WorkBridge.entity.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "user")
@Data
@NoArgsConstructor
public class User {

    @Id
    private ObjectId id;


    @Indexed(name = "userName_unique_sparse", unique = true, sparse = true)
    @NonNull
    private String userName;


    /*
     * Password may be accepted from request JSON where the
     * existing application requires it.
     *
     * WRITE_ONLY prevents Jackson from returning the password
     * in API responses.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NonNull
    private String password;


    @NonNull
    // Backs findByEmail(), used by the password reset flow.
    @Indexed
    private String email;


    private String phoneNumber;


    @NonNull
    private String gender;


    private boolean isDefaultAddress;


    @NonNull
    private String houseNumber;


    @NonNull
    private String street;


    @NonNull
    private String areaName;


    @NonNull
    private String city;


    @NonNull
    private String state;


    @NonNull
    private Integer pincode;


    @NonNull
    private String country;


    // ====================================================
    // FULL ADDRESS
    // ====================================================

    @Transient
    public String getFullAddress() {

        StringBuilder sb =
                new StringBuilder();


        if (houseNumber != null &&
                !houseNumber.isBlank()) {

            sb.append(
                    houseNumber.trim()
            ).append(", ");
        }


        if (street != null &&
                !street.isBlank()) {

            sb.append(
                    street.trim()
            ).append(", ");
        }


        if (areaName != null &&
                !areaName.isBlank()) {

            sb.append(
                    areaName.trim()
            ).append(", ");
        }


        if (city != null &&
                !city.isBlank()) {

            sb.append(
                    city.trim()
            ).append(", ");
        }


        if (state != null &&
                !state.isBlank()) {

            sb.append(
                    state.trim()
            ).append(", ");
        }


        if (pincode != null) {

            sb.append(
                    pincode
            ).append(", ");
        }


        if (country != null &&
                !country.isBlank()) {

            sb.append(
                    country.trim()
            );
        }


        String result =
                sb.toString()
                        .trim();


        if (result.endsWith(",")) {

            result =
                    result.substring(
                            0,
                            result.length() - 1
                    );
        }


        return result;
    }


    // ====================================================
    // LOCATION
    // ====================================================

    private Double latitude;


    private Double longitude;


    // ====================================================
    // TIMESTAMPS
    // ====================================================

    /*
     * Indexed for the admin growth-analytics queries (today/week/
     * month/year new-user counts), which filter on this field
     * directly. Without this, those queries still scan the whole
     * collection even after moving off findAll().
     */
    @Indexed
    private LocalDateTime createdAt;


    private LocalDateTime updatedAt;


    /*
     * Login timestamp.
     *
     * Existing implementation does not yet update this value
     * during login.
     */
    private LocalDateTime lastLoginAt;


    // ====================================================
    // ACCOUNT STATUS
    // ====================================================

    private boolean active = true;
}
