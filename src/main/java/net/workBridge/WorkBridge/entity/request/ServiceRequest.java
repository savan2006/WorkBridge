package net.workBridge.WorkBridge.entity.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "ServiceRequest")
@CompoundIndexes({

        @CompoundIndex(
                name = "request_user_status_idx",
                def = "{'userName': 1, 'status': 1, 'updatedAt': -1}"
        ),

        @CompoundIndex(
                name = "request_worker_status_idx",
                def = "{'acceptedWorkerId': 1, 'status': 1, 'updatedAt': -1}"
        ),

        @CompoundIndex(
                name = "request_status_created_idx",
                def = "{'status': 1, 'createdAt': 1}"
        ),

        @CompoundIndex(
                name = "request_status_updated_idx",
                def = "{'status': 1, 'updatedAt': 1}"
        ),

        @CompoundIndex(
                name = "request_payment_status_idx",
                def = "{'paymentStatus': 1, 'updatedAt': -1}"
        )

})
public class ServiceRequest {

    @Id
    private ObjectId id;


    private String userName;


    @NotBlank(
            message = "Service name is required"
    )
    @Size(
            max = 100,
            message = "Service name cannot exceed 100 characters"
    )
    private String serviceName;


    @NotBlank(
            message = "Description is required"
    )
    @Size(
            min = 5,
            max = 1000,
            message = "Description must be between 5 and 1000 characters"
    )
    private String description;


    private ObjectId acceptedWorkerId;


    private String workerName;


    private ServiceRequestStatus status =
            ServiceRequestStatus.PENDING;


    // ====================================================
    // QUOTATION
    // ====================================================

    private Double workerPrice;


    private Double platformCharge;


    private Double finalPrice;


    // ====================================================
    // WORK
    // ====================================================

    private LocalDateTime acceptedAt;


    private LocalDateTime workStartedAt;


    private LocalDateTime completedAt;


    /*
     * Standalone index for admin growth-analytics count queries,
     * which filter on this field alone with no status - the
     * existing status+createdAt compound index doesn't help there
     * since it isn't a usable prefix without a status filter.
     */
    @Indexed
    private LocalDateTime createdAt;


    private LocalDateTime updatedAt;


    // ====================================================
    // OTP
    // ====================================================

    /*
     * Never store the plaintext OTP.
     *
     * This field contains a BCrypt hash of the OTP.
     */
    private String workStartOtpHash;


    private LocalDateTime otpSentAt;


    private LocalDateTime otpExpiryAt;


    private LocalDateTime otpVerifiedAt;


    private Integer otpAttempts = 0;


    // ====================================================
    // PAYMENT
    // ====================================================

    private String paymentId;


    /*
     * Sparse, not just unique: most requests have no orderId yet
     * (payment happens late in the lifecycle), and a plain unique
     * index would collide the first time two requests both have no
     * value — sparse excludes documents missing the field entirely
     * instead of indexing them as null. findByOrderId runs on every
     * payment verification and webhook call, so this needs to be a
     * real index lookup, not a collection scan.
     */
    @Indexed(unique = true, sparse = true)
    private String orderId;


    private String razorpayPaymentId;


    private String razorpaySignature;


    private String paymentStatus;
}
