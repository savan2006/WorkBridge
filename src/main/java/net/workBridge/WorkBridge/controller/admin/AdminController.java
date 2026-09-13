package net.workBridge.WorkBridge.controller.admin;

import jakarta.validation.Valid;
import net.workBridge.WorkBridge.dto.payment.PaymentResponse;
import net.workBridge.WorkBridge.dto.request.RequestTimelineResponse;
import net.workBridge.WorkBridge.dto.admin.AdminDashboardSummaryResponse;
import net.workBridge.WorkBridge.dto.admin.AdminProfileResponse;
import net.workBridge.WorkBridge.dto.admin.AdminRequestResponse;
import net.workBridge.WorkBridge.dto.admin.AdminReviewResponse;
import net.workBridge.WorkBridge.dto.admin.AdminUpdateRequest;
import net.workBridge.WorkBridge.dto.admin.AdminUserResponse;
import net.workBridge.WorkBridge.dto.admin.AdminWorkerResponse;
import net.workBridge.WorkBridge.entity.admin.Admin;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.admin.AdminDashboardService;
import net.workBridge.WorkBridge.service.admin.AdminPaymentService;
import net.workBridge.WorkBridge.service.admin.AdminRequestService;
import net.workBridge.WorkBridge.service.admin.AdminReviewService;
import net.workBridge.WorkBridge.service.admin.AdminUserService;
import net.workBridge.WorkBridge.service.admin.AdminWorkerService;
import net.workBridge.WorkBridge.service.admin.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminDashboardResponse;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private AdminDashboardService adminDashboardService;

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private AdminPaymentService adminPaymentService;

    @Autowired
    private AdminWorkerService adminWorkerService;

    @Autowired
    private AdminRequestService adminRequestService;

    @Autowired
    private AdminReviewService adminReviewService;


    // ====================================================
    // GET LOGGED-IN ADMIN
    // ====================================================

    @GetMapping
    public ResponseEntity<AdminProfileResponse> getAdmin() {

        String userName =
                getAuthenticatedUserName();


        Admin admin =
                adminService.findByUsername(
                        userName
                );


        if (admin == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        return ResponseEntity.ok(
                convertToProfileResponse(
                        admin
                )
        );
    }


    // ====================================================
    // DASHBOARD
    // ====================================================

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse>
    getDashboard() {

        return ResponseEntity.ok(
                adminDashboardService
                        .getDashboardData()
        );
    }


    // ====================================================
    // UPDATE LOGGED-IN ADMIN
    // ====================================================

    @PutMapping
    public ResponseEntity<AdminProfileResponse>
    updateAdmin(
            @Valid
            @RequestBody
            AdminUpdateRequest request
    ) {

        String userName =
                getAuthenticatedUserName();


        Admin existingAdmin =
                adminService.findByUsername(
                        userName
                );


        if (existingAdmin == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        /*
         * Only the fields explicitly allowed by the DTO
         * are passed to the service.
         */
        Admin updatedAdmin =
                adminService.updateAdmin(
                        existingAdmin,
                        request.getUserName(),
                        request.getPassword()
                );


        return ResponseEntity.ok(
                convertToProfileResponse(
                        updatedAdmin
                )
        );
    }


    // ====================================================
    // DEACTIVATE LOGGED-IN ADMIN
    // ====================================================

    @DeleteMapping
    public ResponseEntity<String> deleteAdmin() {

        String userName =
                getAuthenticatedUserName();


        Admin admin =
                adminService.deleteUserByUsername(
                        userName
                );


        if (admin == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        SecurityContextHolder.clearContext();


        return ResponseEntity.ok(
                "Admin account deactivated successfully."
        );
    }


    // ====================================================
    // USERS - GET ALL
    // ====================================================

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserResponse>>
    getAllUsers() {

        return ResponseEntity.ok(
                adminUserService.getAllUsers()
        );
    }


    // ====================================================
    // USERS - GET BY ID
    // ====================================================

    @GetMapping("/users/{userId}")
    public ResponseEntity<AdminUserResponse>
    getUserById(
            @PathVariable String userId
    ) {

        AdminUserResponse user =
                adminUserService.getUserById(
                        userId
                );


        if (user == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        return ResponseEntity.ok(
                user
        );
    }


    // ====================================================
    // USERS - SEARCH
    // ====================================================

    @GetMapping("/users/search")
    public ResponseEntity<List<AdminUserResponse>>
    searchUsers(
            @RequestParam String userName
    ) {

        return ResponseEntity.ok(
                adminUserService.searchUsers(
                        userName
                )
        );
    }


    // ====================================================
    // USERS - DELETE
    // ====================================================

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<String>
    deleteUserById(
            @PathVariable String userId
    ) {

        boolean deleted =
                adminUserService.deleteUser(
                        userId
                );


        if (!deleted) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "User not found or invalid user ID."
                    );
        }


        return ResponseEntity.ok(
                "User deactivated successfully."
        );
    }


    // ====================================================
    // WORKERS - GET ALL
    // ====================================================

    @GetMapping("/workers")
    public ResponseEntity<List<AdminWorkerResponse>>
    getAllWorkers() {

        return ResponseEntity.ok(
                adminWorkerService.getAllWorkers()
        );
    }


    // ====================================================
    // WORKERS - GET BY ID
    // ====================================================

    @GetMapping("/workers/{workerId}")
    public ResponseEntity<AdminWorkerResponse>
    getWorkerById(
            @PathVariable String workerId
    ) {

        AdminWorkerResponse worker =
                adminWorkerService.getWorkerById(
                        workerId
                );


        if (worker == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        return ResponseEntity.ok(
                worker
        );
    }


    // ====================================================
    // WORKERS - SEARCH
    // ====================================================

    @GetMapping("/workers/search")
    public ResponseEntity<AdminWorkerResponse>
    searchWorker(
            @RequestParam String userName
    ) {

        AdminWorkerResponse worker =
                adminWorkerService.searchWorker(
                        userName
                );


        if (worker == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        return ResponseEntity.ok(
                worker
        );
    }


    // ====================================================
    // WORKERS - DELETE
    // ====================================================

    @DeleteMapping("/workers/{workerId}")
    public ResponseEntity<String>
    deleteWorker(
            @PathVariable String workerId
    ) {

        boolean deleted =
                adminWorkerService.deleteWorker(
                        workerId
                );


        if (!deleted) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Worker not found."
                    );
        }


        return ResponseEntity.ok(
                "Worker deactivated successfully."
        );
    }


    // ====================================================
    // WORKERS - COMPLETED JOBS
    // ====================================================

    @GetMapping(
            "/workers/{workerId}/completed-jobs"
    )
    public ResponseEntity<List<ServiceRequest>>
    completedJobs(
            @PathVariable String workerId
    ) {

        return ResponseEntity.ok(
                adminWorkerService.completedJobs(
                        workerId
                )
        );
    }


    // ====================================================
    // WORKERS - VERIFY
    // ====================================================

    @PutMapping(
            "/workers/{workerId}/verify"
    )
    public ResponseEntity<String>
    verifyWorker(
            @PathVariable String workerId
    ) {

        boolean success =
                adminWorkerService.verifyWorker(
                        workerId
                );


        if (!success) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Worker not found."
                    );
        }


        return ResponseEntity.ok(
                "Worker verified successfully."
        );
    }


    // ====================================================
    // WORKERS - UNVERIFY
    // ====================================================

    @PutMapping(
            "/workers/{workerId}/unverify"
    )
    public ResponseEntity<String>
    unVerifyWorker(
            @PathVariable String workerId
    ) {

        boolean success =
                adminWorkerService.unVerifyWorker(
                        workerId
                );


        if (!success) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Worker not found."
                    );
        }


        return ResponseEntity.ok(
                "Worker unverified successfully."
        );
    }


    // ====================================================
    // WORKERS - AVAILABLE
    // ====================================================

    @GetMapping("/workers/available")
    public ResponseEntity<List<AdminWorkerResponse>>
    availableWorkers() {

        return ResponseEntity.ok(
                adminWorkerService.availableWorkers()
        );
    }


    // ====================================================
    // WORKERS - VERIFIED
    // ====================================================

    @GetMapping("/workers/verified")
    public ResponseEntity<List<AdminWorkerResponse>>
    verifiedWorkers() {

        return ResponseEntity.ok(
                adminWorkerService.verifiedWorkers()
        );
    }


    // ====================================================
    // WORKERS - PROFESSION
    // ====================================================

    @GetMapping("/workers/profession")
    public ResponseEntity<List<AdminWorkerResponse>>
    profession(
            @RequestParam String profession
    ) {

        return ResponseEntity.ok(
                adminWorkerService.profession(
                        profession
                )
        );
    }


    // ====================================================
    // REQUESTS - GET ALL
    // ====================================================

    @GetMapping("/requests")
    public ResponseEntity<List<AdminRequestResponse>>
    getAllRequests() {

        return ResponseEntity.ok(
                adminRequestService.getAllRequests()
        );
    }


    // ====================================================
    // REQUESTS - GET BY ID
    // ====================================================

    @GetMapping("/requests/{requestId}")
    public ResponseEntity<AdminRequestResponse>
    getRequestById(
            @PathVariable String requestId
    ) {

        return ResponseEntity.ok(
                adminRequestService.getRequestById(
                        requestId
                )
        );
    }


    // ====================================================
    // REQUESTS - FILTER BY STATUS
    // ====================================================

    @GetMapping("/requests/status")
    public ResponseEntity<List<AdminRequestResponse>>
    getRequestsByStatus(
            @RequestParam ServiceRequestStatus status
    ) {

        return ResponseEntity.ok(
                adminRequestService.getRequestsByStatus(
                        status
                )
        );
    }


    // ====================================================
    // REQUESTS - CANCEL
    // ====================================================

    @PutMapping(
            "/requests/{requestId}/cancel"
    )
    public ResponseEntity<String>
    cancelRequest(
            @PathVariable String requestId
    ) {

        adminRequestService.cancelRequest(
                requestId
        );


        return ResponseEntity.ok(
                "Request cancelled successfully."
        );
    }


    // ====================================================
    // REQUESTS - CLOSE
    // ====================================================

    @PutMapping(
            "/requests/{requestId}/close"
    )
    public ResponseEntity<String>
    closeRequest(
            @PathVariable String requestId
    ) {

        adminRequestService.closeRequest(
                requestId
        );


        return ResponseEntity.ok(
                "Request closed successfully."
        );
    }


    // ====================================================
    // REQUESTS - RESOLVE DISPUTE (REQUIRE PAYMENT)
    // ====================================================

    /*
     * For a request auto-escalated to DISPUTE (customer never
     * confirmed/rejected completion in time) where the admin has
     * determined the work was genuinely done and payment is owed.
     * Reopens it as PAYMENT_PENDING and notifies the customer with
     * a real payment link — see AdminRequestService for why this
     * can't just auto-charge them.
     *
     * The other two resolutions for a disputed request are the
     * existing cancel/close endpoints above: cancel (work wasn't
     * done, worker isn't paid) or close (admin is waiving it).
     */
    @PutMapping(
            "/requests/{requestId}/resolve-dispute/require-payment"
    )
    public ResponseEntity<String>
    resolveDisputeRequirePayment(
            @PathVariable String requestId
    ) {

        adminRequestService.resolveDisputeRequirePayment(
                requestId
        );


        return ResponseEntity.ok(
                "Dispute resolved — customer notified that payment is due."
        );
    }


    // ====================================================
    // REQUESTS - TIMELINE
    // ====================================================

    @GetMapping(
            "/requests/{requestId}/timeline"
    )
    public ResponseEntity<RequestTimelineResponse>
    timeline(
            @PathVariable String requestId
    ) {

        return ResponseEntity.ok(
                adminRequestService.timeline(
                        requestId
                )
        );
    }


    // ====================================================
    // REQUESTS - OTP STATUS
    // ====================================================

    @GetMapping(
            "/requests/{requestId}/otp-status"
    )
    public ResponseEntity<Boolean>
    otpStatus(
            @PathVariable String requestId
    ) {

        return ResponseEntity.ok(
                adminRequestService.otpVerified(
                        requestId
                )
        );
    }


    // ====================================================
    // REQUESTS - PAYMENT STATUS
    // ====================================================

    @GetMapping(
            "/requests/{requestId}/payment-status"
    )
    public ResponseEntity<String>
    paymentStatus(
            @PathVariable String requestId
    ) {

        return ResponseEntity.ok(
                adminRequestService.paymentStatus(
                        requestId
                )
        );
    }


    // ====================================================
    // REQUESTS - RATING
    // ====================================================

    @GetMapping(
            "/requests/{requestId}/rating"
    )
    public ResponseEntity<Integer>
    rating(
            @PathVariable String requestId
    ) {

        return ResponseEntity.ok(
                adminRequestService.rating(
                        requestId
                )
        );
    }


    // ====================================================
    // REQUESTS - REVIEW
    // ====================================================

    @GetMapping(
            "/requests/{requestId}/review"
    )
    public ResponseEntity<String>
    review(
            @PathVariable String requestId
    ) {

        return ResponseEntity.ok(
                adminRequestService.review(
                        requestId
                )
        );
    }


    // ====================================================
    // PAYMENTS - EARNINGS
    // ====================================================

    @GetMapping("/payments/earnings")
    public ResponseEntity<Double>
    totalEarnings() {

        return ResponseEntity.ok(
                adminPaymentService
                        .totalPlatformEarnings()
        );
    }


    // ====================================================
    // PAYMENTS - HISTORY
    // ====================================================

    @GetMapping("/payments/history")
    public ResponseEntity<List<PaymentResponse>>
    paymentHistory() {

        return ResponseEntity.ok(
                adminPaymentService
                        .paymentHistory()
        );
    }


    // ====================================================
    // REVIEWS - ALL
    // ====================================================

    @GetMapping("/reviews")
    public ResponseEntity<List<AdminReviewResponse>>
    getAllReviews() {

        return ResponseEntity.ok(
                adminReviewService.getAllReviews()
        );
    }


    // ====================================================
    // REVIEWS - BY ID
    // ====================================================

    @GetMapping("/reviews/{reviewId}")
    public ResponseEntity<AdminReviewResponse>
    getReviewById(
            @PathVariable String reviewId
    ) {

        AdminReviewResponse review =
                adminReviewService.getReviewById(
                        reviewId
                );


        if (review == null) {

            return ResponseEntity
                    .notFound()
                    .build();
        }


        return ResponseEntity.ok(
                review
        );
    }


    // ====================================================
    // REVIEWS - DELETE
    // ====================================================

    @DeleteMapping("/reviews/{reviewId}")
    public ResponseEntity<String>
    deleteReview(
            @PathVariable String reviewId
    ) {

        boolean deleted =
                adminReviewService.deleteReview(
                        reviewId
                );


        if (!deleted) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Review not found."
                    );
        }


        return ResponseEntity.ok(
                "Review deleted successfully."
        );
    }


    // ====================================================
    // REVIEWS - WORKER
    // ====================================================

    @GetMapping(
            "/reviews/worker/{workerId}"
    )
    public ResponseEntity<List<AdminReviewResponse>>
    workerReviews(
            @PathVariable String workerId
    ) {

        return ResponseEntity.ok(
                adminReviewService.workerReviews(
                        workerId
                )
        );
    }


    // ====================================================
    // REVIEWS - WORKER AVERAGE
    // ====================================================

    @GetMapping(
            "/reviews/worker/{workerId}/average"
    )
    public ResponseEntity<Double>
    workerAverageRating(
            @PathVariable String workerId
    ) {

        return ResponseEntity.ok(
                adminReviewService.averageRating(
                        workerId
                )
        );
    }


    // ====================================================
    // GET AUTHENTICATED ADMIN
    // ====================================================

    private String getAuthenticatedUserName() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();


        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new SecurityException(
                    "Authentication is required"
            );
        }


        return authentication.getName();
    }


    // ====================================================
    // CONVERT ADMIN → DTO
    // ====================================================

    private AdminProfileResponse
    convertToProfileResponse(
            Admin admin
    ) {

        AdminProfileResponse response =
                new AdminProfileResponse();


        if (admin.getId() != null) {

            response.setId(
                    admin.getId()
                            .toHexString()
            );
        }


        response.setUserName(
                admin.getUserName()
        );


        response.setActive(
                admin.isActive()
        );


        return response;
    }
}
