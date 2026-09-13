package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminCompletionAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AdminCompletionAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Completion Analytics
    // ----------------------------------------------------

    public AdminCompletionAnalyticsResponse
    getCompletionAnalytics() {

        AdminCompletionAnalyticsResponse response =
                new AdminCompletionAnalyticsResponse();

        long pending =
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.PENDING
                );

        long completed =
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.COMPLETED
                );

        long closed =
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.CLOSED
                );

        long cancelled =
                serviceRequestRepository.countByStatus(
                        ServiceRequestStatus.CANCELLED
                );

        long total =
                pending +
                        completed +
                        closed +
                        cancelled;

        if (total == 0) {

            response.setCompletionPercentage(0.0);

            response.setCancellationPercentage(0.0);

            response.setPendingPercentage(0.0);

            return response;

        }

        long totalCompleted =
                completed + closed;


        // ------------------------------------------------
        // Completion Percentage
        // ------------------------------------------------

        double completionPercentage =

                totalCompleted * 100.0 / total;


        // ------------------------------------------------
        // Cancellation Percentage
        // ------------------------------------------------

        double cancellationPercentage =

                cancelled * 100.0 / total;


        // ------------------------------------------------
        // Pending Percentage
        // ------------------------------------------------

        double pendingPercentage =

                pending * 100.0 / total;


        response.setCompletionPercentage(
                round(completionPercentage)
        );

        response.setCancellationPercentage(
                round(cancellationPercentage)
        );

        response.setPendingPercentage(
                round(pendingPercentage)
        );

        return response;

    }


    // ----------------------------------------------------
    // Round Percentage
    // ----------------------------------------------------

    private Double round(Double value) {

        return MathUtils.round2(
                value
        );

    }

}
