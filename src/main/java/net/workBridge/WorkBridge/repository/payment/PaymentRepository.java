package net.workBridge.WorkBridge.repository.payment;

import net.workBridge.WorkBridge.entity.payment.Payment;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository
        extends MongoRepository<Payment, ObjectId> {


    // ====================================================
    // BASIC
    // ====================================================

    long countByStatus(
            String status
    );


    // ====================================================
    // REQUEST
    // ====================================================

    Optional<Payment>
    findByServiceRequestId(
            ObjectId serviceRequestId
    );


    boolean existsByServiceRequestId(
            ObjectId serviceRequestId
    );


    // ====================================================
    // PAYMENT GATEWAY REFERENCE (field names kept from the
    // Previous payment-gateway field names; now populated by the dummy
    // payment flow)
    // ====================================================

    Optional<Payment>
    findByRazorpayOrderId(
            String razorpayOrderId
    );


    Optional<Payment>
    findByRazorpayPaymentId(
            String razorpayPaymentId
    );


    boolean existsByRazorpayPaymentId(
            String razorpayPaymentId
    );


    // ====================================================
    // STATUS
    // ====================================================

    List<Payment>
    findByStatus(
            String status
    );


    List<Payment>
    findByStatusOrderByCreatedAtDesc(
            String status
    );
}
