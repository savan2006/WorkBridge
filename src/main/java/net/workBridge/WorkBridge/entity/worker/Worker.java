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

/*
 * The compound index below backs findAvailableVerifiedWorkers() in
 * WorkerService — the exact filter shape of that query, in the same
 * field order. This is called every time a service request is
 * created (the hottest path in the app), and without this index
 * MongoDB has to scan every worker document on every single call.
 */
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


    // ====================================================
    // LOGIN INFORMATION
    // ====================================================

    @Indexed(name = "worker_userName_unique_sparse", unique = true, sparse = true)
    private String userName;


    /*
     * Password may be accepted from request JSON where the
     * existing application requires it.
     *
     * WRITE_ONLY prevents Jackson from returning the password
     * in API responses.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;


    // Backs findByEmail(), used by the password reset flow.
    @Indexed
    private String email;


    private String phoneNumber;


    private String gender;


    // ====================================================
    // PROFESSIONAL INFORMATION
    // ====================================================

    private String profession;


    private Integer experience;


    private String description;


    // ====================================================
    // ADDRESS
    // ====================================================

    private String houseNumber;


    private String street;


    private String areaName;


    private String city;


    private String state;


    private Integer pincode;


    private String country;


    // ====================================================
    // LOCATION
    // ====================================================

    private Double latitude;


    private Double longitude;


    // ====================================================
    // WORKER STATUS
    // ====================================================

    /*
     * active:
     * true  = account can be used
     * false = account has been disabled
     */
    private boolean active = true;


    /*
     * verified:
     * true  = admin verified worker
     * false = not verified
     */
    private boolean verified = false;


    /*
     * available:
     * true  = worker can receive new jobs
     * false = worker is currently busy
     */
    private boolean available = false;


    // ====================================================
    // RATING / JOB STATISTICS
    // ====================================================

    private Integer completedJobs = 0;


    private Double averageRating = 0.0;


    private Integer totalReviews = 0;


    // ====================================================
    // PORTFOLIO
    // ====================================================

    private List<String> portfolioImages =
            new ArrayList<>();


    // ====================================================
    // TIMESTAMPS
    // ====================================================

    /*
     * Indexed for the same reason as User.createdAt - backs the
     * admin worker-growth-analytics count() queries.
     */
    @Indexed
    private LocalDateTime createdAt;


    private LocalDateTime updatedAt;
}
