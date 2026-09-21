package net.workBridge.WorkBridge.entity.worker;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Document(collection = "worker")
@CompoundIndexes({
        @CompoundIndex(
                name = "profession_available_verified_active_idx",
                def = "{'profession': 1, 'available': 1, 'verified': 1, 'active': 1}"
        )
})
@Data
@NoArgsConstructor
public class Worker {

    @Id
    private ObjectId id;

    @Indexed(name = "worker_userName_unique_sparse", unique = true, sparse = true)
    private String userName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @Indexed
    private String email;

    private String phoneNumber;

    private String gender;

    // Professional information

    private String profession;

    private Integer experience;

    private String description;

    // Address

    private String houseNumber;

    private String street;

    private String areaName;

    private String city;

    private String state;

    private Integer pincode;

    private String country;



    private Double latitude;

    private Double longitude;


    // true = account can be used
    // false = account is disabled
    private boolean active = true;

    // true = verified by admin
    // false = not verified
    private boolean verified = false;

    // true = can receive new jobs
    // false = currently unavailable
    private boolean available = false;



    private Integer completedJobs = 0;

    private Double averageRating = 0.0;

    private Integer totalReviews = 0;


    // images for portfolio of the worker, can be used to showcase previous work

    private List<String> portfolioImages = new ArrayList<>();

    // Used for admin worker-growth analytics
    @Indexed
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
