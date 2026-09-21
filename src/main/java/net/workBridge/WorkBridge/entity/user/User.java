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

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NonNull
    private String password;

    // Used by findByEmail() in the password reset flow
    @Indexed
    @NonNull
    private String email;

    private String phoneNumber;

    @NonNull
    private String gender;

    // Address details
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


    @Transient
    public String getFullAddress() {

        StringBuilder sb = new StringBuilder();

        if (houseNumber != null && !houseNumber.isBlank()) {
            sb.append(houseNumber.trim()).append(", ");
        }
        if (street != null && !street.isBlank()) {
            sb.append(street.trim()).append(", ");
        }
        if (areaName != null && !areaName.isBlank()) {
            sb.append(areaName.trim()).append(", ");
        }
        if (city != null && !city.isBlank()) {
            sb.append(city.trim()).append(", ");
        }
        if (state != null && !state.isBlank()) {
            sb.append(state.trim()).append(", ");
        }
        if (pincode != null) {
            sb.append(pincode).append(", ");
        }
        if (country != null && !country.isBlank()) {
            sb.append(country.trim());
        }

        String result = sb.toString().trim();

        // Remove the last comma if one is present
        if (result.endsWith(",")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
    // Location
    private Double latitude;

    private Double longitude;

    // Used for admin growth analytics
    @Indexed
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;



    private LocalDateTime lastLoginAt;

    private boolean active = true;
}
