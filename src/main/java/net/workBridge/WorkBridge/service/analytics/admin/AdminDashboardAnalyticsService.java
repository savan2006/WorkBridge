package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminDashboardResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AdminDashboardAnalyticsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private RatingRepository ratingRepository;

    public AdminDashboardResponse getDashboard() {

        AdminDashboardResponse response = new AdminDashboardResponse();

        response.setTotalUsers(
                userRepository.count()
        );

        response.setTotalWorkers(
                workerRepository.count()
        );

        response.setVerifiedWorkers(
                workerRepository.countByVerifiedTrue()
        );

        response.setAvailableWorkers(
                workerRepository.countByAvailableTrue()
        );

        response.setBusyWorkers(
                workerRepository.countByAvailableFalse()
        );

        response.setPendingRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.PENDING
                )
        );

        response.setCompletedRequests(
                countCompletedRequests()
        );

        response.setCancelledRequests(
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.CANCELLED
                )
        );

        response.setTodayRevenue(
                getTodayRevenue()
        );

        response.setPlatformRevenue(
                getPlatformRevenue()
        );

        response.setAverageRating(
                getAverageRating()
        );

        response.setTotalReviews(
                ratingRepository.count()
        );

        response.setPendingPayments(
                getPendingPayments()
        );

        return response;

    }

    // ----------------------------------------------------
    // Completed Requests
    // ----------------------------------------------------

    private Long countCompletedRequests() {

        long completed =
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.COMPLETED
                );

        long closed =
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.CLOSED
                );

        return completed + closed;

    }

    // ----------------------------------------------------
    // Today's Revenue
    // ----------------------------------------------------

    private Double getTodayRevenue() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        double revenue = 0;

        LocalDate today = LocalDate.now();

        for (ServiceRequest request : requests) {

            if (request.getCompletedAt() == null) {
                continue;
            }

            if (!request.getCompletedAt().toLocalDate().equals(today)) {
                continue;
            }

            if (!"SUCCESS".equalsIgnoreCase(
                    request.getPaymentStatus()
            )) {
                continue;
            }

            if (request.getPlatformCharge() == null) {
                continue;
            }

            revenue += request.getPlatformCharge();

        }

        return MathUtils.round2(
                revenue
        );

    }

    // ----------------------------------------------------
    // Platform Revenue
    // ----------------------------------------------------

    private Double getPlatformRevenue() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        double revenue = 0;

        for (ServiceRequest request : requests) {

            if (!"SUCCESS".equalsIgnoreCase(
                    request.getPaymentStatus()
            )) {
                continue;
            }

            if (request.getPlatformCharge() == null) {
                continue;
            }

            revenue += request.getPlatformCharge();

        }

        return MathUtils.round2(
                revenue
        );

    }

    // ----------------------------------------------------
    // Average Rating
    // ----------------------------------------------------

    private Double getAverageRating() {

        List<Rating> ratings =
                ratingRepository.findAll();

        if (ratings.isEmpty()) {
            return 0.0;
        }

        double total = 0;
        int count = 0;

        for (Rating rating : ratings) {

            if (rating.getRating() == null) {
                continue;
            }

            total += rating.getRating();
            count++;

        }

        if (count == 0) {
            return 0.0;
        }

        return MathUtils.round2(
                (total / count)
        );

    }

    // ----------------------------------------------------
    // Pending Payments
    // ----------------------------------------------------

    private Long getPendingPayments() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        long pending = 0;

        for (ServiceRequest request : requests) {

            if (request.getStatus() != ServiceRequestStatus.COMPLETED &&
                    request.getStatus() != ServiceRequestStatus.CLOSED) {
                continue;
            }

            if (!"SUCCESS".equalsIgnoreCase(request.getPaymentStatus())) {
                pending++;
            }

        }

        return pending;

    }

}
