package net.workBridge.WorkBridge.service.analytics.worker;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.worker.WorkerPerformanceResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class WorkerPerformanceAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    public WorkerPerformanceResponse getPerformance(
            String userName
    ) {

        Worker worker =
                workerRepository.findByUserName(userName);

        WorkerPerformanceResponse response =
                new WorkerPerformanceResponse();

        if (worker == null) {

            return response;

        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByAcceptedWorkerId(
                        worker.getId()
                );

        int accepted = 0;
        int completed = 0;
        int cancelled = 0;

        long completionMinutes = 0;
        long responseMinutes = 0;

        int completionCount = 0;
        int responseCount = 0;

        for (ServiceRequest request : requests) {

            if (request.getStatus() ==
                    ServiceRequestStatus.ACCEPTED) {

                accepted++;

            }

            if (request.getStatus() ==
                    ServiceRequestStatus.WORK_STARTED) {

                accepted++;

            }

            if (request.getStatus() ==
                    ServiceRequestStatus.COMPLETED) {

                accepted++;
                completed++;

            }

            if (request.getStatus() ==
                    ServiceRequestStatus.CLOSED) {

                accepted++;
                completed++;

            }

            if (request.getStatus() ==
                    ServiceRequestStatus.CANCELLED) {

                accepted++;
                cancelled++;

            }

            if (request.getWorkStartedAt() != null &&
                    request.getCompletedAt() != null) {

                completionMinutes +=

                        Duration.between(

                                request.getWorkStartedAt(),

                                request.getCompletedAt()

                        ).toMinutes();

                completionCount++;

            }

            if (request.getCreatedAt() != null &&
                    request.getAcceptedAt() != null) {

                responseMinutes +=

                        Duration.between(

                                request.getCreatedAt(),

                                request.getAcceptedAt()

                        ).toMinutes();

                responseCount++;

            }

        }

        int totalRequests =
                requests.size();

        response.setAcceptanceRate(
                MathUtils.safePercentage(
                        accepted,
                        totalRequests
                )
        );

        response.setCompletionRate(
                MathUtils.safePercentage(
                        completed,
                        accepted
                )
        );

        response.setCancellationRate(
                MathUtils.safePercentage(
                        cancelled,
                        accepted
                )
        );

        response.setAverageCompletionTime(
                completionCount == 0
                        ? 0
                        : MathUtils.round2(
                                completionMinutes / (double) completionCount
                        )
        );

        response.setAverageResponseTime(
                responseCount == 0
                        ? 0
                        : MathUtils.round2(
                                responseMinutes / (double) responseCount
                        )
        );

        return response;

    }

}
