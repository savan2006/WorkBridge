package net.workBridge.WorkBridge.service.analytics.worker;

import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WorkerJobAnalyticsService {
    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    // ----------------------------------------------------
// Common Job Counter
// ----------------------------------------------------

    private Long getJobCount(

            String userName,

            ServiceRequestStatus status

    ) {

        Worker worker =
                workerRepository.findByUserName(
                        userName
                );

        if (worker == null) {

            return 0L;

        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByAcceptedWorkerId(
                        worker.getId()
                );

        long count = 0;

        for (ServiceRequest request : requests) {

            if (request.getStatus() == status) {

                count++;

            }

        }

        return count;

    }


    public Long getPendingJobs(
            String userName
    ) {

        return getJobCount(

                userName,

                ServiceRequestStatus.PENDING

        );

    }


    public Long getAcceptedJobs(
            String userName
    ) {

        return getJobCount(

                userName,

                ServiceRequestStatus.ACCEPTED

        );

    }


    public Long getWorkStartedJobs(
            String userName
    ) {

        return getJobCount(

                userName,

                ServiceRequestStatus.WORK_STARTED

        );

    }


    public Long getCompletedJobs(
            String userName
    ) {

        return getJobCount(

                userName,

                ServiceRequestStatus.COMPLETED

        );

    }


    public Long getCancelledJobs(
            String userName
    ) {

        return getJobCount(

                userName,

                ServiceRequestStatus.CANCELLED

        );

    }


    public Long getClosedJobs(
            String userName
    ) {

        return getJobCount(

                userName,

                ServiceRequestStatus.CLOSED

        );

    }

}
