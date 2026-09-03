package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPlatformHealthResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminPlatformHealthAnalyticsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Platform Health
    // ----------------------------------------------------

    public AdminPlatformHealthResponse getPlatformHealth() {

        AdminPlatformHealthResponse response =
                new AdminPlatformHealthResponse();


        // ------------------------------------------------
        // Active Users
        // ------------------------------------------------

        long activeUsers =
                getActiveUsers();


        // ------------------------------------------------
        // Active Workers
        // ------------------------------------------------

        long activeWorkers =
                getActiveWorkers();


        // ------------------------------------------------
        // Active Requests
        // ------------------------------------------------

        long activeRequests =
                getActiveRequests();


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setActiveUsers(
                activeUsers
        );

        response.setActiveWorkers(
                activeWorkers
        );

        response.setActiveRequests(
                activeRequests
        );

        return response;

    }


    // ----------------------------------------------------
    // Active Users
    // ----------------------------------------------------

    private long getActiveUsers() {

        List<User> users =
                userRepository.findAll();

        LocalDateTime activeSince =
                LocalDateTime.now()
                        .minusDays(30);

        long count = 0;

        for (User user : users) {

            if (user.getLastLoginAt() == null) {
                continue;
            }

            if (!user.getLastLoginAt()
                    .isBefore(activeSince)) {

                count++;

            }

        }

        return count;

    }


    // ----------------------------------------------------
    // Active Workers
    // ----------------------------------------------------

    private long getActiveWorkers() {

        List<Worker> workers =
                workerRepository.findAll();


        long count = 0;


        for (Worker worker :
                workers) {

            if (worker == null) {

                continue;
            }


            /*
             * A worker is considered active only when the account
             * itself is active, the worker is verified, and the
             * worker is currently available for jobs.
             */
            if (worker.isActive() &&
                    worker.isVerified() &&
                    worker.isAvailable()) {

                count++;
            }
        }


        return count;
    }


    // ----------------------------------------------------
    // Active Requests
    // ----------------------------------------------------

    private long getActiveRequests() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        long count = 0;

        for (ServiceRequest request : requests) {

            ServiceRequestStatus status =
                    request.getStatus();

            if (status == null) {
                continue;
            }


            if (status == ServiceRequestStatus.PENDING ||
                    status == ServiceRequestStatus.ACCEPTED ||
                    status == ServiceRequestStatus.WORK_STARTED) {

                count++;

            }

        }

        return count;

    }

}
