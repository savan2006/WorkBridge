package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerRiskResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AdminWorkerRiskAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Worker Risk Analytics
    // ----------------------------------------------------

    public AdminWorkerRiskResponse getWorkerRiskAnalytics() {

        AdminWorkerRiskResponse response =
                new AdminWorkerRiskResponse();

        List<Worker> workers =
                workerRepository.findAll();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        // ------------------------------------------------
        // Cancelled Jobs Per Worker
        // ------------------------------------------------

        Map<String, Long> cancelledJobs =
                new HashMap<>();


        // ------------------------------------------------
        // Process Requests
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            if (request.getAcceptedWorkerId() == null) {
                continue;
            }

            if (request.getStatus() !=
                    ServiceRequestStatus.CANCELLED) {

                continue;
            }

            String workerId =
                    request.getAcceptedWorkerId()
                            .toHexString();

            cancelledJobs.put(
                    workerId,
                    cancelledJobs.getOrDefault(
                            workerId,
                            0L
                    ) + 1
            );

        }


        // ------------------------------------------------
        // Frequently Cancelled Workers
        // ------------------------------------------------

        long frequentlyCancelledWorkers = 0;

        for (Worker worker : workers) {

            if (worker.getId() == null) {
                continue;
            }

            String workerId =
                    worker.getId()
                            .toHexString();

            long cancelled =
                    cancelledJobs.getOrDefault(
                            workerId,
                            0L
                    );

            /*
             * A worker is considered frequently cancelled
             * when they have 3 or more cancelled jobs.
             */

            if (cancelled >= 3) {

                frequentlyCancelledWorkers++;

            }

        }


        // ------------------------------------------------
        // Low Rated Workers
        // ------------------------------------------------

        long lowRatedWorkers = 0;

        for (Worker worker : workers) {

            Double rating =
                    worker.getAverageRating();

            /*
             * Workers with reviews and rating below 3.0
             * are considered low rated.
             */

            if (rating != null &&
                    worker.getTotalReviews() != null &&
                    worker.getTotalReviews() > 0 &&
                    rating < 3.0) {

                lowRatedWorkers++;

            }

        }


        // ------------------------------------------------
        // Workers With No Reviews
        // ------------------------------------------------

        long workersWithNoReviews = 0;

        for (Worker worker : workers) {

            Integer totalReviews =
                    worker.getTotalReviews();

            if (totalReviews == null ||
                    totalReviews == 0) {

                workersWithNoReviews++;

            }

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setFrequentlyCancelledWorkers(
                frequentlyCancelledWorkers
        );

        response.setLowRatedWorkers(
                lowRatedWorkers
        );

        response.setWorkersWithNoReviews(
                workersWithNoReviews
        );

        return response;

    }

}
