package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminJobGrowthResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminJobGrowthAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Job Growth Analytics
    // ----------------------------------------------------

    public AdminJobGrowthResponse getJobGrowthAnalytics() {

        AdminJobGrowthResponse response =
                new AdminJobGrowthResponse();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        long completedJobs = 0;

        long cancelledJobs = 0;

        long closedJobs = 0;


        // ------------------------------------------------
        // Process Requests
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            if (request.getStatus() == null) {
                continue;
            }

            String status =
                    request.getStatus()
                            .toString()
                            .trim()
                            .toUpperCase();


            // --------------------------------------------
            // Completed Jobs
            // --------------------------------------------

            if (status.equals("COMPLETED")) {

                completedJobs++;

            }


            // --------------------------------------------
            // Cancelled Jobs
            // --------------------------------------------

            else if (status.equals("CANCELLED") ||
                    status.equals("CANCELED")) {

                cancelledJobs++;

            }


            // --------------------------------------------
            // Closed Jobs
            // --------------------------------------------

            else if (status.equals("CLOSED")) {

                closedJobs++;

            }

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setCompletedJobs(
                completedJobs
        );

        response.setCancelledJobs(
                cancelledJobs
        );

        response.setClosedJobs(
                closedJobs
        );

        return response;

    }

}
