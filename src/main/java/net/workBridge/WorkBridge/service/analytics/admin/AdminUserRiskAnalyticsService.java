package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminUserRiskResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.workBridge.WorkBridge.entity.user.User;

@Service
public class AdminUserRiskAnalyticsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // User Risk Analytics
    // ----------------------------------------------------

    public AdminUserRiskResponse getUserRiskAnalytics() {

        AdminUserRiskResponse response =
                new AdminUserRiskResponse();


        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        // ------------------------------------------------
        // Count Cancelled Requests Per User
        // ------------------------------------------------

        Map<String, Long> cancelledRequests =
                new HashMap<>();


        for (ServiceRequest request : requests) {

            if (request.getUserName() == null ||
                    request.getUserName().trim().isEmpty()) {

                continue;
            }


            if (request.getStatus() == null) {
                continue;
            }


            if (!request.getStatus()
                    .name()
                    .equalsIgnoreCase("CANCELLED")) {

                continue;
            }


            String userName =
                    request.getUserName()
                            .trim();


            cancelledRequests.put(
                    userName,
                    cancelledRequests.getOrDefault(
                            userName,
                            0L
                    ) + 1
            );

        }


        // ------------------------------------------------
        // High Cancellation Users
        // ------------------------------------------------

        long highCancellationUsers = 0;


        for (Long cancelled :
                cancelledRequests.values()) {

            /*
             * User is considered high cancellation risk
             * when they cancelled 3 or more requests.
             */

            if (cancelled >= 3) {

                highCancellationUsers++;

            }

        }


        // ------------------------------------------------
        // Fake Requests
        // ------------------------------------------------

        long fakeRequests = 0;


        /*
         * Track repeated requests from the same user
         * for the same service within a short period.
         */

        Map<String, Integer> recentRequests =
                new HashMap<>();


        for (ServiceRequest request : requests) {

            if (isFakeRequest(
                    request,
                    recentRequests
            )) {

                fakeRequests++;

            }

        }


        // ------------------------------------------------
        // Spam Reports
        // ------------------------------------------------

        /*
         * Your current project does not have a
         * SpamReport entity or report field.
         *
         * Therefore we cannot calculate real spam
         * reports yet.
         */

        long spamReports = 0;


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setHighCancellationUsers(
                highCancellationUsers
        );

        response.setSpamReports(
                spamReports
        );

        response.setFakeRequests(
                fakeRequests
        );


        return response;

    }


    // ----------------------------------------------------
    // Fake Request Detection
    // ----------------------------------------------------

    private boolean isFakeRequest(
            ServiceRequest request,
            Map<String, Integer> recentRequests
    ) {

        // --------------------------------------------
        // Missing User
        // --------------------------------------------

        if (request.getUserName() == null ||
                request.getUserName()
                        .trim()
                        .isEmpty()) {

            return true;

        }


        // --------------------------------------------
        // Missing Service
        // --------------------------------------------

        if (request.getServiceName() == null ||
                request.getServiceName()
                        .trim()
                        .isEmpty()) {

            return true;

        }


        // --------------------------------------------
        // Missing Description
        // --------------------------------------------

        if (request.getDescription() == null ||
                request.getDescription()
                        .trim()
                        .isEmpty()) {

            return true;

        }


        // --------------------------------------------
        // Missing Creation Time
        // --------------------------------------------

        if (request.getCreatedAt() == null) {

            return false;

        }


        // --------------------------------------------
        // Repeated Requests
        // --------------------------------------------

        String userName =
                request.getUserName()
                        .trim()
                        .toLowerCase();


        String serviceName =
                request.getServiceName()
                        .trim()
                        .toLowerCase();


        String key =
                userName
                        + "|"
                        + serviceName;


        Integer count =
                recentRequests.getOrDefault(
                        key,
                        0
                );


        recentRequests.put(
                key,
                count + 1
        );


        /*
         * More than 5 requests for the same service
         * by the same user is considered suspicious.
         */

        if (count >= 5) {

            return true;

        }


        return false;

    }

}
