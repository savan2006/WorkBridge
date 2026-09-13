package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
public class AdminPaymentAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Payment Analytics
    // ----------------------------------------------------

    public AdminPaymentAnalyticsResponse getPaymentAnalytics() {

        AdminPaymentAnalyticsResponse response =
                new AdminPaymentAnalyticsResponse();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        long successful = 0;

        long pending = 0;

        long failed = 0;

        long refunded = 0;


        // ------------------------------------------------
        // Process Payments
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            if (request.getPaymentStatus() == null) {
                continue;
            }

            String status =
                    request.getPaymentStatus()
                            .trim()
                            .toUpperCase();


            switch (status) {

                case "SUCCESS":
                case "SUCCESSFUL":
                case "PAID":

                    successful++;
                    break;


                case "PENDING":

                    pending++;
                    break;


                case "FAILED":
                case "FAILURE":

                    failed++;
                    break;


                case "REFUNDED":

                    refunded++;
                    break;


                default:
                    break;

            }

        }


        // ------------------------------------------------
        // Payment Success Rate
        // ------------------------------------------------

        long totalPayments =
                successful +
                        pending +
                        failed +
                        refunded;

        double successRate = 0.0;

        if (totalPayments > 0) {

            successRate =
                    successful * 100.0
                            / totalPayments;

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setSuccessfulPayments(
                successful
        );

        response.setPendingPayments(
                pending
        );

        response.setFailedPayments(
                failed
        );

        response.setRefundedPayments(
                refunded
        );

        response.setPaymentSuccessRate(
                round(successRate)
        );

        return response;

    }


    // ----------------------------------------------------
    // Round Percentage
    // ----------------------------------------------------

    private Double round(
            Double value
    ) {

        return MathUtils.round2(
                value
        );

    }

}
