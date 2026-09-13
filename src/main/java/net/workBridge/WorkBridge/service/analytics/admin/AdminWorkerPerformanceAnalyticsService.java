package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerPerformanceResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminWorkerPerformanceAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private WorkerRepository workerRepository;


    // ----------------------------------------------------
    // Worker Performance
    // ----------------------------------------------------

    public AdminWorkerPerformanceResponse
    getWorkerPerformance() {

        AdminWorkerPerformanceResponse response =
                new AdminWorkerPerformanceResponse();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        // ------------------------------------------------
        // Rates
        // ------------------------------------------------

        response.setAcceptanceRate(
                calculateAcceptanceRate(requests)
        );

        response.setCompletionRate(
                calculateCompletionRate(requests)
        );

        response.setCancellationRate(
                calculateCancellationRate(requests)
        );


        // ------------------------------------------------
        // Worker Completion Performance
        // ------------------------------------------------

        Map<String, List<Long>> workerCompletionTimes =
                calculateWorkerCompletionTimes(requests);


        List<AdminWorkerPerformanceResponse.WorkerPerformanceItem>
                workerPerformance =
                createWorkerPerformanceList(
                        workerCompletionTimes
                );


        // ------------------------------------------------
        // Fastest Workers
        // ------------------------------------------------

        List<AdminWorkerPerformanceResponse.WorkerPerformanceItem>
                fastestWorkers =
                new ArrayList<>(
                        workerPerformance
                );

        fastestWorkers.sort(
                Comparator.comparing(
                        AdminWorkerPerformanceResponse
                                .WorkerPerformanceItem
                                ::getAverageCompletionTimeHours
                )
        );


        // ------------------------------------------------
        // Slowest Workers
        // ------------------------------------------------

        List<AdminWorkerPerformanceResponse.WorkerPerformanceItem>
                slowestWorkers =
                new ArrayList<>(
                        workerPerformance
                );

        slowestWorkers.sort(
                Comparator.comparing(
                                AdminWorkerPerformanceResponse
                                        .WorkerPerformanceItem
                                        ::getAverageCompletionTimeHours
                        )
                        .reversed()
        );


        response.setFastestWorkers(
                fastestWorkers
                        .stream()
                        .limit(10)
                        .toList()
        );

        response.setSlowestWorkers(
                slowestWorkers
                        .stream()
                        .limit(10)
                        .toList()
        );

        return response;

    }


    // ----------------------------------------------------
    // Acceptance Rate
    // ----------------------------------------------------

    private Double calculateAcceptanceRate(
            List<ServiceRequest> requests
    ) {

        if (requests.isEmpty()) {
            return 0.0;
        }

        long acceptedRequests =
                requests.stream()
                        .filter(
                                request ->
                                        request.getAcceptedAt() != null
                        )
                        .count();

        double rate =
                acceptedRequests * 100.0
                        / requests.size();

        return round(rate);

    }


    // ----------------------------------------------------
    // Completion Rate
    // ----------------------------------------------------

    private Double calculateCompletionRate(
            List<ServiceRequest> requests
    ) {

        if (requests.isEmpty()) {
            return 0.0;
        }

        long completedRequests =
                requests.stream()
                        .filter(
                                request ->
                                        request.getStatus()
                                                == ServiceRequestStatus.COMPLETED
                                                ||
                                                request.getStatus()
                                                        == ServiceRequestStatus.CLOSED
                        )
                        .count();

        double rate =
                completedRequests * 100.0
                        / requests.size();

        return round(rate);

    }


    // ----------------------------------------------------
    // Cancellation Rate
    // ----------------------------------------------------

    private Double calculateCancellationRate(
            List<ServiceRequest> requests
    ) {

        if (requests.isEmpty()) {
            return 0.0;
        }

        long cancelledRequests =
                requests.stream()
                        .filter(
                                request ->
                                        request.getStatus()
                                                == ServiceRequestStatus.CANCELLED
                        )
                        .count();

        double rate =
                cancelledRequests * 100.0
                        / requests.size();

        return round(rate);

    }


    // ----------------------------------------------------
    // Calculate Worker Completion Times
    // ----------------------------------------------------

    private Map<String, List<Long>>
    calculateWorkerCompletionTimes(
            List<ServiceRequest> requests
    ) {

        Map<String, List<Long>> result =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getAcceptedWorkerId() == null) {
                continue;
            }

            if (request.getAcceptedWorkerId() == null ||
                    request.getCompletedAt() == null) {
                continue;
            }

            if (request.getStatus()
                    != ServiceRequestStatus.COMPLETED
                    &&
                    request.getStatus()
                            != ServiceRequestStatus.CLOSED) {
                continue;
            }

            LocalDateTime startedAt =
                    request.getWorkStartedAt();

            LocalDateTime completedAt =
                    request.getCompletedAt();

            if (completedAt.isBefore(startedAt)) {
                continue;
            }

            long hours =
                    Duration.between(
                            startedAt,
                            completedAt
                    ).toMinutes();

            result
                    .computeIfAbsent(
                            request.getAcceptedWorkerId().toString(),
                            key -> new ArrayList<>()
                    )
                    .add(hours);

        }

        return result;

    }


    // ----------------------------------------------------
    // Create Worker Performance List
    // ----------------------------------------------------

    private List<AdminWorkerPerformanceResponse.WorkerPerformanceItem>
    createWorkerPerformanceList(
            Map<String, List<Long>> workerCompletionTimes
    ) {

        List<AdminWorkerPerformanceResponse.WorkerPerformanceItem>
                result =
                new ArrayList<>();

        List<Worker> workers =
                workerRepository.findAll();

        Map<String, Worker> workerMap =
                new HashMap<>();

        for (Worker worker : workers) {

            if (worker.getId() == null) {
                continue;
            }

            workerMap.put(
                    worker.getId().toHexString(),
                    worker
            );

        }


        for (
                Map.Entry<String, List<Long>> entry :
                workerCompletionTimes.entrySet()
        ) {

            Worker worker =
                    workerMap.get(
                            entry.getKey()
                    );

            if (worker == null) {
                continue;
            }

            List<Long> times =
                    entry.getValue();

            if (times.isEmpty()) {
                continue;
            }

            long totalMinutes = 0;

            for (Long time : times) {

                totalMinutes += time;

            }

            double averageMinutes =
                    totalMinutes * 1.0
                            / times.size();

            double averageHours =
                    averageMinutes / 60.0;


            AdminWorkerPerformanceResponse
                    .WorkerPerformanceItem dto =
                    new AdminWorkerPerformanceResponse
                            .WorkerPerformanceItem();

            dto.setWorkerId(
                    worker.getId().toHexString()
            );

            dto.setUserName(
                    worker.getUserName()
            );

            dto.setProfession(
                    worker.getProfession()
            );

            dto.setAverageCompletionTimeHours(
                    round(averageHours)
            );

            dto.setCompletedJobs(
                    (long) times.size()
            );

            result.add(dto);

        }

        return result;

    }


    // ----------------------------------------------------
    // Round
    // ----------------------------------------------------

    private Double round(Double value) {

        return MathUtils.round2(
                value
        );

    }

}
