package net.workBridge.WorkBridge.entity.payment;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "Payment")
@CompoundIndexes({

        @CompoundIndex(
                name = "payment_status_created_idx",
                def = "{'status': 1, 'paidAt': -1}"
        )

})
public class Payment {

    @Id
    private ObjectId id;


    /*
     * One payment record per WorkBridge service request.
     */
    @Indexed(unique = true)
    private ObjectId serviceRequestId;


    // ====================================================
    // AMOUNT
    // ====================================================

    private Double amount;


    // ====================================================
    // PAYMENT METHOD
    // ====================================================

    private String paymentMethod;


    // ====================================================
    // INTERNAL TRANSACTION
    // ====================================================

    private String transactionId;


    // ====================================================
    // PAYMENT STATUS
    // ====================================================

    private PaymentStatus status;


    // ====================================================
    // PAYMENT GATEWAY REFERENCE (field names kept from the
    // Previous payment-gateway field names; now populated by the dummy
    // payment flow)
    // ====================================================

    private String razorpayOrderId;


    private String razorpayPaymentId;


    /*
     * Signature is stored only for server-side audit/reconciliation.
     * Never expose this field in an API response.
     */
    private String razorpaySignature;


    // ====================================================
    // TIMESTAMPS
    // ====================================================

    private LocalDateTime createdAt;


    private LocalDateTime paidAt;
}
