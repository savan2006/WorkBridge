package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentRiskResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;

@Service
public class AdminPaymentRiskAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    @Autowired
    private PaymentRepository paymentRepository;


    // ----------------------------------------------------
    // Payment Risk Analytics
    // ----------------------------------------------------

    public AdminPaymentRiskResponse getPaymentRiskAnalytics() {

        AdminPaymentRiskResponse response =
                new AdminPaymentRiskResponse();


        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        /*
         * ServiceRequest.paymentStatus only ever holds "ORDER_CREATED"
         * or "SUCCESS" (see RazorpayOrderCreationService /
         * RazorpayPaymentService / RazorpayWebhookPaymentProcessor) —
         * a failed payment never touches that field, it only ever
         * updates the separate Payment document's own status to
         * PaymentStatus.FAILED. Counting on ServiceRequest.paymentStatus
         * for "FAILED" meant this dashboard always reported zero failed
         * payments, no matter how many actually happened. The Payment
         * collection is the real source of truth for payment outcomes.
         */
        List<net.workBridge.WorkBridge.entity.payment.Payment> failedPaymentRecords =
                paymentRepository.findByStatus(
                        PaymentStatus.FAILED.name()
                );

        long failedPayments =
                failedPaymentRecords.size();

        Set<org.bson.types.ObjectId> failedPaymentRequestIds =
                new HashSet<>();

        for (net.workBridge.WorkBridge.entity.payment.Payment failedPayment : failedPaymentRecords) {

            if (failedPayment.getServiceRequestId() != null) {

                failedPaymentRequestIds.add(
                        failedPayment.getServiceRequestId()
                );
            }
        }


        long suspiciousPayments = 0;

        long duplicatePayments = 0;


        Set<String> paymentIds =
                new HashSet<>();

        Set<String> orderIds =
                new HashSet<>();


        Set<String> duplicatePaymentIds =
                new HashSet<>();

        Set<String> duplicateOrderIds =
                new HashSet<>();


        // ------------------------------------------------
        // Process Payments
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            // --------------------------------------------
            // Duplicate Payment ID
            // --------------------------------------------

            String paymentId =
                    request.getPaymentId();

            if (paymentId != null &&
                    !paymentId.trim().isEmpty()) {

                paymentId =
                        paymentId.trim();

                if (!paymentIds.add(paymentId)) {

                    duplicatePaymentIds.add(
                            paymentId
                    );

                }

            }


            // --------------------------------------------
            // Duplicate Order ID
            // --------------------------------------------

            String orderId =
                    request.getOrderId();

            if (orderId != null &&
                    !orderId.trim().isEmpty()) {

                orderId =
                        orderId.trim();

                if (!orderIds.add(orderId)) {

                    duplicateOrderIds.add(
                            orderId
                    );

                }

            }

        }


        // ------------------------------------------------
        // Duplicate Payments
        // ------------------------------------------------

        duplicatePayments =
                duplicatePaymentIds.size()
                        + duplicateOrderIds.size();


        // ------------------------------------------------
        // Suspicious Payments
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            if (isSuspiciousPayment(request, failedPaymentRequestIds)) {

                suspiciousPayments++;

            }

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setFailedPayments(
                failedPayments
        );

        response.setSuspiciousPayments(
                suspiciousPayments
        );

        response.setDuplicatePayments(
                duplicatePayments
        );


        return response;

    }


    // ----------------------------------------------------
    // Suspicious Payment Detection
    // ----------------------------------------------------

    private boolean isSuspiciousPayment(
            ServiceRequest request,
            Set<org.bson.types.ObjectId> failedPaymentRequestIds
    ) {

        // --------------------------------------------
        // Failed Payment With Existing Payment ID
        //
        // A failed attempt is only worth flagging as
        // suspicious once it's paired with a real payment
        // record (paymentId) — a request that simply never
        // got as far as creating an order isn't a risk
        // signal on its own.
        // --------------------------------------------

        if (failedPaymentRequestIds.contains(request.getId()) &&
                request.getPaymentId() != null &&
                !request.getPaymentId()
                        .trim()
                        .isEmpty()) {

            return true;

        }


        // --------------------------------------------
        // Invalid Final Price
        // --------------------------------------------

        if (request.getFinalPrice() != null &&
                request.getFinalPrice() < 0) {

            return true;

        }


        // --------------------------------------------
        // Invalid Worker Price
        // --------------------------------------------

        if (request.getWorkerPrice() != null &&
                request.getWorkerPrice() < 0) {

            return true;

        }


        // --------------------------------------------
        // Invalid Platform Charge
        // --------------------------------------------

        if (request.getPlatformCharge() != null &&
                request.getPlatformCharge() < 0) {

            return true;

        }


        return false;

    }

}
