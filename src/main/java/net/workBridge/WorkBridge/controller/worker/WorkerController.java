package net.workBridge.WorkBridge.controller.worker;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.worker.OtpVerificationRequest;
import net.workBridge.WorkBridge.dto.worker.WorkerArrivalRequest;
import net.workBridge.WorkBridge.dto.request.ServiceRequestResponse;
import net.workBridge.WorkBridge.dto.worker.WorkerProfileResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.dto.common.ApiResponse;
import net.workBridge.WorkBridge.service.worker.WorkerDashboardService;
import net.workBridge.WorkBridge.service.worker.WorkerJobService;
import net.workBridge.WorkBridge.service.worker.WorkerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/worker")
@Slf4j
public class WorkerController {

    @Autowired
    private WorkerService workerService;

    @Autowired
    private WorkerJobService workerJobService;

    @Autowired
    private WorkerDashboardService workerDashboardService;


    // ====================================================
    // GET LOGGED-IN WORKER
    // ====================================================

    @GetMapping
    public ResponseEntity<ApiResponse<WorkerProfileResponse>> getWorker() {

        String userName = getAuthenticatedUserName();

        Worker worker = workerService.findByUsername(userName);

        if (worker == null) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, 404, "Worker not found", null));
        }

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        200,
                        "Worker profile retrieved successfully",
                        convertToProfileResponse(worker)
                )
        );
    }


    // ====================================================
    // DEACTIVATE LOGGED-IN WORKER
    // ====================================================

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> deleteWorker() {

        String userName = getAuthenticatedUserName();

        Worker worker = workerService.findByUsername(userName);

        if (worker == null) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, 404, "Worker not found", null));
        }

        workerService.deleteUserByUsername(userName);

        SecurityContextHolder.clearContext();

        log.info("Worker account deactivated: userName={}", userName);

        return ResponseEntity.ok(
                new ApiResponse<>(true, 200, "Worker account deactivated successfully", null)
        );
    }


    // ====================================================
    // SEND ARRIVAL OTP
    // ====================================================

    @PostMapping("/job/send-otp")
    public ResponseEntity<ApiResponse<String>> sendOtp(
            @Valid @RequestBody WorkerArrivalRequest request
    ) {

        return workerJobService.sendArrivalOtp(request, getAuthenticatedUserName());
    }


    // ====================================================
    // VERIFY OTP
    // ====================================================

    @PostMapping("/job/verify-otp")
    public ResponseEntity<ApiResponse<String>> verifyOtp(
            @Valid @RequestBody OtpVerificationRequest request
    ) {

        return workerJobService.verifyOtp(request, getAuthenticatedUserName());
    }


    // ====================================================
    // COMPLETE JOB
    // ====================================================

    @PostMapping("/job/complete")
    public ResponseEntity<ApiResponse<String>> completeJob(
            @Valid @RequestBody WorkerArrivalRequest request
    ) {

        return workerJobService.completeJob(request, getAuthenticatedUserName());
    }


    // ====================================================
    // CURRENT JOBS
    // ====================================================

    @GetMapping("/dashboard/current")
    public ResponseEntity<ApiResponse<List<ServiceRequestResponse>>> currentJobs() {

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        200,
                        "Current jobs retrieved successfully",
                        workerDashboardService.getCurrentJobs(getAuthenticatedUserName())
                )
        );
    }


    // ====================================================
    // COMPLETED JOBS
    // ====================================================

    @GetMapping("/dashboard/completed")
    public ResponseEntity<ApiResponse<List<ServiceRequestResponse>>> completedJobs() {

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        200,
                        "Completed jobs retrieved successfully",
                        workerDashboardService.getCompletedJobs(getAuthenticatedUserName())
                )
        );
    }


    // ====================================================
    // ALL JOBS
    // ====================================================

    @GetMapping("/dashboard/all")
    public ResponseEntity<ApiResponse<List<ServiceRequestResponse>>> allJobs() {

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        200,
                        "All jobs retrieved successfully",
                        workerDashboardService.getAllJobs(getAuthenticatedUserName())
                )
        );
    }


    // ====================================================
    // AUTHENTICATED USERNAME
    // ====================================================

    private String getAuthenticatedUserName() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new SecurityException("Authentication is required");
        }

        return authentication.getName();
    }


    // ====================================================
    // WORKER → PROFILE DTO
    // ====================================================

    private WorkerProfileResponse convertToProfileResponse(Worker worker) {

        WorkerProfileResponse response = new WorkerProfileResponse();

        response.setUserName(worker.getUserName());
        response.setEmail(worker.getEmail());
        response.setPhoneNumber(worker.getPhoneNumber());
        response.setGender(worker.getGender());
        response.setProfession(worker.getProfession());
        response.setExperience(worker.getExperience());
        response.setDescription(worker.getDescription());
        response.setHouseNumber(worker.getHouseNumber());
        response.setStreet(worker.getStreet());
        response.setAreaName(worker.getAreaName());
        response.setCity(worker.getCity());
        response.setState(worker.getState());
        response.setPincode(worker.getPincode());
        response.setCountry(worker.getCountry());
        response.setLatitude(worker.getLatitude());
        response.setLongitude(worker.getLongitude());
        response.setAverageRating(worker.getAverageRating());
        response.setTotalReviews(worker.getTotalReviews());
        response.setCompletedJobs(worker.getCompletedJobs());
        response.setAvailable(worker.isAvailable());
        response.setVerified(worker.isVerified());

        if (worker.getCreatedAt() != null) {
            response.setCreatedAt(worker.getCreatedAt().toString());
        }

        if (worker.getUpdatedAt() != null) {
            response.setUpdatedAt(worker.getUpdatedAt().toString());
        }

        return response;
    }
}
