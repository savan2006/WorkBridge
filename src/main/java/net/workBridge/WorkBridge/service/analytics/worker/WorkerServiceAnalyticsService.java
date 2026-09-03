package net.workBridge.WorkBridge.service.analytics.worker;

import net.workBridge.WorkBridge.dto.analytics.worker.WorkerServiceAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class WorkerServiceAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    public WorkerServiceAnalyticsResponse getServiceAnalytics(
            String userName
    ) {

        Worker worker =
                workerRepository.findByUserName(userName);

        WorkerServiceAnalyticsResponse response =
                new WorkerServiceAnalyticsResponse();

        if (worker == null) {

            response.setMostRequestedService("");

            response.setMostCompletedService("");

            response.setMonthlyPerformance(0.0);

            response.setServiceDistribution(
                    new HashMap<>()
            );

            return response;

        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByAcceptedWorkerId(
                        worker.getId()
                );

        Map<String, Integer> requested =
                new HashMap<>();

        Map<String, Integer> completed =
                new HashMap<>();

        Map<String, Integer> distribution =
                new HashMap<>();

        int monthlyCompleted = 0;

        int monthlyTotal = 0;

        LocalDate now =
                LocalDate.now();

        for (ServiceRequest request : requests) {

            String service =
                    request.getServiceName();

            if (service == null) {

                continue;

            }

            requested.put(

                    service,

                    requested.getOrDefault(
                            service,
                            0
                    ) + 1

            );

            distribution.put(

                    service,

                    distribution.getOrDefault(
                            service,
                            0
                    ) + 1

            );

            if (request.getStatus() ==
                    ServiceRequestStatus.COMPLETED ||

                    request.getStatus() ==
                            ServiceRequestStatus.CLOSED) {

                completed.put(

                        service,

                        completed.getOrDefault(
                                service,
                                0
                        ) + 1

                );

            }

            if (request.getCompletedAt() != null &&
                    request.getCompletedAt().getMonth() ==
                            now.getMonth() &&
                    request.getCompletedAt().getYear() ==
                            now.getYear()) {

                monthlyTotal++;

                if (request.getStatus() ==
                        ServiceRequestStatus.COMPLETED ||

                        request.getStatus() ==
                                ServiceRequestStatus.CLOSED) {

                    monthlyCompleted++;

                }

            }

        }

        response.setMostRequestedService(

                getHighest(requested)

        );

        response.setMostCompletedService(

                getHighest(completed)

        );

        if (monthlyTotal == 0) {

            response.setMonthlyPerformance(
                    0.0
            );

        } else {

            response.setMonthlyPerformance(

                    Math.round(

                            (monthlyCompleted * 100.0 /
                                    monthlyTotal)

                                    * 100

                    ) / 100.0

            );

        }

        response.setServiceDistribution(
                distribution
        );

        return response;

    }

    // ----------------------------------------------------
    // Common Method
    // ----------------------------------------------------

    private String getHighest(
            Map<String, Integer> map
    ) {

        String result = "";

        int max = 0;

        for (Map.Entry<String, Integer> entry :
                map.entrySet()) {

            if (entry.getValue() > max) {

                max = entry.getValue();

                result = entry.getKey();

            }

        }

        return result;

    }

}
