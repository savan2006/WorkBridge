package net.workBridge.WorkBridge.service.user;

import net.workBridge.WorkBridge.dto.request.ServiceRequestResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.exception.common.ResourceNotFoundException;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserDashboardService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private UserRepository userRepository;


    // ====================================================
    // CURRENT JOBS
    // ====================================================

    private static final List<ServiceRequestStatus> CURRENT_STATUSES = List.of(
            ServiceRequestStatus.PENDING,
            ServiceRequestStatus.ACCEPTED,
            ServiceRequestStatus.QUOTATION_SENT,
            ServiceRequestStatus.QUOTATION_ACCEPTED,
            ServiceRequestStatus.OTP_SENT,
            ServiceRequestStatus.WORK_STARTED,
            ServiceRequestStatus.IN_PROGRESS,
            ServiceRequestStatus.DISPUTE,
            ServiceRequestStatus.WORKER_COMPLETED,
            ServiceRequestStatus.PAYMENT_PENDING,
            ServiceRequestStatus.PAYMENT_SUCCESS
    );

    private static final List<ServiceRequestStatus> HISTORY_STATUSES = List.of(
            ServiceRequestStatus.COMPLETED,
            ServiceRequestStatus.CLOSED,
            ServiceRequestStatus.CANCELLED,
            ServiceRequestStatus.QUOTATION_REJECTED
    );


    public List<ServiceRequestResponse> currentJobs(String userName) {

        User user = userRepository.findByUserName(userName);

        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByUserNameAndStatusIn(
                        userName, CURRENT_STATUSES
                );

        return convertList(requests);
    }


    // ====================================================
    // HISTORY
    // ====================================================

    public List<ServiceRequestResponse> history(String userName) {

        User user = userRepository.findByUserName(userName);

        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findByUserNameAndStatusIn(
                        userName, HISTORY_STATUSES
                );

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
