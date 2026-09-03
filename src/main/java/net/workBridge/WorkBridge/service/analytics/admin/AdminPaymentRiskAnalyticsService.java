package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentRiskResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.worker.Worker;

@Service
public class AdminPaymentRiskAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Payment Risk Analytics
    // ----------------------------------------------------

    public AdminPaymentRiskResponse getPaymentRiskAnalytics() {

        AdminPaymentRiskResponse response =
                new AdminPaymentRiskResponse();


        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        long failedPayments = 0;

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

            String paymentStatus =
                    request.getPaymentStatus();


            // --------------------------------------------
            // Failed Payments
            // --------------------------------------------

            if (paymentStatus != null &&
                    paymentStatus.equalsIgnoreCase("FAILED")) {

                failedPayments++;

            }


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

            if (isSuspiciousPayment(request)) {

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
            ServiceRequest request
    ) {

        String paymentStatus =
                request.getPaymentStatus();


        // --------------------------------------------
        // No Payment Information
        // --------------------------------------------

        if (paymentStatus == null ||
                paymentStatus.trim().isEmpty()) {

            return false;

        }


        // --------------------------------------------
        // Failed Payment With Existing Payment ID
        // --------------------------------------------

        if (paymentStatus.equalsIgnoreCase("FAILED") &&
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
