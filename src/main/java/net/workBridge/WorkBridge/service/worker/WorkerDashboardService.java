package net.workBridge.WorkBridge.service.worker;

import net.workBridge.WorkBridge.dto.request.ServiceRequestResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class WorkerDashboardService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    private static final List<ServiceRequestStatus> CURRENT_JOB_STATUSES = List.of(
            ServiceRequestStatus.ACCEPTED,
            ServiceRequestStatus.QUOTATION_SENT,
            ServiceRequestStatus.QUOTATION_ACCEPTED,
            ServiceRequestStatus.OTP_SENT,
            ServiceRequestStatus.WORK_STARTED,
            ServiceRequestStatus.IN_PROGRESS,
            ServiceRequestStatus.DISPUTE,
            ServiceRequestStatus.WORKER_COMPLETED,
            ServiceRequestStatus.PAYMENT_PENDING
    );

    private static final List<ServiceRequestStatus> COMPLETED_JOB_STATUSES = List.of(
            ServiceRequestStatus.COMPLETED,
            ServiceRequestStatus.CLOSED
    );


    // ====================================================
    // CURRENT JOBS
    // ====================================================

    public List<ServiceRequestResponse> getCurrentJobs(String userName) {

        Worker worker = workerRepository.findByUserName(userName);

        if (worker == null) {
            return List.of();
        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByAcceptedWorkerIdAndStatusIn(
                        worker.getId(), CURRENT_JOB_STATUSES
                );

        return convertList(requests);
    }


    // ====================================================
    // COMPLETED JOBS
    // ====================================================

    public List<ServiceRequestResponse> getCompletedJobs(String userName) {

        Worker worker = workerRepository.findByUserName(userName);

        if (worker == null) {
            return List.of();
        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByAcceptedWorkerIdAndStatusIn(
                        worker.getId(), COMPLETED_JOB_STATUSES
                );

        return convertList(requests);
    }


    // ====================================================
    // ALL JOBS
    // ====================================================

    public List<ServiceRequestResponse> getAllJobs(String userName) {

        Worker worker = workerRepository.findByUserName(userName);

        if (worker == null) {
            return List.of();
        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByAcceptedWorkerId(worker.getId());

        return convertList(requests);
    }


    // ====================================================
    // ENTITY → DTO
    // ====================================================

    private List<ServiceRequestResponse> convertList(List<ServiceRequest> requests) {

        List<ServiceRequestResponse> response = new ArrayList<>();

        if (requests == null) {
            return response;
        }

        for (ServiceRequest request : requests) {

            ServiceRequestResponse item = ServiceRequestResponse.from(request);

            if (item != null) {
                response.add(item);
            }
        }

        return response;
    }
}
