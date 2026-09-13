package net.workBridge.WorkBridge.service.admin;

import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import net.workBridge.WorkBridge.repository.admin.AdminRepository;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminDashboardResponse;
import net.workBridge.WorkBridge.service.payment.PaymentService;

@Service
public class AdminDashboardService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RatingRepository ratingRepository;


    // ====================================================
    // DASHBOARD
    // ====================================================

    public AdminDashboardResponse getDashboardData() {

        AdminDashboardResponse dashboard =
                new AdminDashboardResponse();


        // =================================================
        // USER / WORKER / ADMIN COUNTS
        // =================================================

        dashboard.setTotalUsers(
                userRepository.count()
        );


        dashboard.setTotalWorkers(
                workerRepository.count()
        );


        dashboard.setTotalAdmins(
                adminRepository.count()
        );


        // =================================================
        // SERVICE REQUEST COUNTS
        // =================================================

        dashboard.setTotalServiceRequests(
                serviceRequestRepository.count()
        );


        dashboard.setPendingRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.PENDING
                )
        );


        dashboard.setWorkerCompletedRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.WORKER_COMPLETED
                )
        );

        dashboard.setCompletedRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.COMPLETED
                )
        );


        dashboard.setClosedRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.CLOSED
                )
        );


        dashboard.setCancelledRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.CANCELLED
                )
        );


        // =================================================
        // ACTIVE REQUESTS
        // =================================================
        /*
         * These are requests which still require some
         * action from the user, worker, or payment flow.
         *
         * PAYMENT_SUCCESS is intentionally not included
         * because PaymentService now moves the request
         * directly to COMPLETED.
         */

        long activeRequests = 0;


        activeRequests += count(
                ServiceRequestStatus.ACCEPTED
        );


        activeRequests += count(
                ServiceRequestStatus.QUOTATION_SENT
        );


        activeRequests += count(
                ServiceRequestStatus.QUOTATION_ACCEPTED
        );


        activeRequests += count(
                ServiceRequestStatus.OTP_SENT
        );


        activeRequests += count(
                ServiceRequestStatus.WORK_STARTED
        );


        activeRequests += count(
                ServiceRequestStatus.IN_PROGRESS
        );


        activeRequests += count(
                ServiceRequestStatus.DISPUTE
        );


        activeRequests += count(
                ServiceRequestStatus.WORKER_COMPLETED
        );


        activeRequests += count(
                ServiceRequestStatus.PAYMENT_PENDING
        );


        /*
         * PENDING is intentionally separate because the
         * dashboard already exposes pendingRequests.
         */

        dashboard.setActiveRequests(
                activeRequests
        );


        // =================================================
        // PAYMENT INFORMATION
        // =================================================

        List<Payment> payments =
                paymentRepository.findAll();


        long successfulPayments = 0;

        double totalPaymentAmount = 0.0;


        for (Payment payment : payments) {

            if (payment == null) {
                continue;
            }


            if (payment.getStatus() != PaymentStatus.CAPTURED) {

                continue;
            }


            successfulPayments++;


            if (payment.getAmount() != null) {

                totalPaymentAmount +=
                        payment.getAmount();
            }
        }


        dashboard.setSuccessfulPayments(
                successfulPayments
        );


        dashboard.setTotalPaymentAmount(
                round(totalPaymentAmount)
        );


        // =================================================
        // PLATFORM REVENUE
        // =================================================
        /*
         * PlatformCharge belongs to ServiceRequest,
         * not Payment.
         *
         * A charge is counted only when:
         *
         * 1. Payment succeeded
         * 2. Request is COMPLETED or CLOSED
         */

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        double totalPlatformRevenue = 0.0;


        for (ServiceRequest request : requests) {

            if (request == null) {
                continue;
            }


            if (request.getPlatformCharge() == null) {
                continue;
            }


            boolean paymentSuccessful =
                    "SUCCESS".equals(
                            request.getPaymentStatus()
                    );


            boolean requestFinished =
                    request.getStatus()
                            == ServiceRequestStatus.COMPLETED
                            ||
                            request.getStatus()
                                    == ServiceRequestStatus.CLOSED;


            if (paymentSuccessful &&
                    requestFinished) {

                totalPlatformRevenue +=
                        request.getPlatformCharge();
            }
        }


        dashboard.setTotalPlatformRevenue(
                round(totalPlatformRevenue)
        );


        // =================================================
        // RATING INFORMATION
        // =================================================

        List<Rating> ratings =
                ratingRepository.findAll();


        long totalRatings = 0;

        double totalRatingValue = 0.0;


        for (Rating rating : ratings) {

            if (rating == null ||
                    rating.getRating() == null) {

                continue;
            }


            totalRatings++;


            totalRatingValue +=
                    rating.getRating();
        }


        dashboard.setTotalRatings(
                totalRatings
        );


        double overallAverageRating = 0.0;


        if (totalRatings > 0) {

            overallAverageRating =
                    totalRatingValue /
                            totalRatings;
        }


        dashboard.setOverallAverageRating(
                round(overallAverageRating)
        );


        return dashboard;
    }


    // ====================================================
    // COUNT STATUS
    // ====================================================

    private long count(
            ServiceRequestStatus status
    ) {

        return serviceRequestRepository
                .countByStatus(status);
    }


    // ====================================================
    // ROUND DECIMAL
    // ====================================================

    private double round(
            double value
    ) {

        return net.workBridge.WorkBridge.util.MathUtils.round2(
                value
        );
    }
}
