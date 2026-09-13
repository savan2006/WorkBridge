package net.workBridge.WorkBridge.service.worker;

import net.workBridge.WorkBridge.dto.worker.OtpVerificationRequest;
import net.workBridge.WorkBridge.dto.worker.WorkerArrivalRequest;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.notification.mail.ServerToUserMail;
import net.workBridge.WorkBridge.service.user.UserNotificationDispatcher;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.dto.common.ApiResponse;
import net.workBridge.WorkBridge.service.notification.sms.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@Slf4j
public class WorkerJobService {

    /*
     * Long enough that a worker fumbling with their phone at the
     * customer's door doesn't get locked out, short enough that a
     * code intercepted or guessed later can't still be used.
     *
     * Configurable via workbridge.otp.validity-minutes /
     * workbridge.otp.max-attempts (WORKBRIDGE_OTP_VALIDITY_MINUTES /
     * WORKBRIDGE_OTP_MAX_ATTEMPTS) — these used to be hardcoded
     * constants that two documented-but-dead env vars had zero
     * effect on. Defaults here match the previous hardcoded values
     * exactly.
     */
    @Value("${workbridge.otp.validity-minutes:10}")
    private int otpValidMinutes;

    @Value("${workbridge.otp.max-attempts:3}")
    private int maxOtpAttempts;

    private static final int OTP_RESEND_SECONDS = 60;


    private final SecureRandom secureRandom =
            new SecureRandom();


    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    @Autowired
    private ServerToUserMail serverToUserMail;


    @Autowired
    private UserNotificationDispatcher userNotificationDispatcher;


    @Autowired
    private UserRepository userRepository;


    @Autowired
    private SmsService smsService;


    @Autowired
    private WorkerService workerService;


    @Autowired
    private MongoTemplate mongoTemplate;


    @Autowired
    private PasswordEncoder passwordEncoder;


    // ====================================================
    // SEND ARRIVAL OTP
    // ====================================================

    public ResponseEntity<ApiResponse<String>> sendArrivalOtp(
            WorkerArrivalRequest arrivalRequest,
            String userName
    ) {

        if (arrivalRequest == null) {
            return response(HttpStatus.BAD_REQUEST, false, "Request data is required.", null);
        }

        if (userName == null || userName.isBlank()) {
            return response(HttpStatus.UNAUTHORIZED, false, "Authentication is required.", null);
        }

        // ------------------------------------------------
        // Find worker
        // ------------------------------------------------

        Worker worker = workerService.findByUsername(userName);

        if (worker == null) {
            return response(HttpStatus.NOT_FOUND, false, "Worker not found.", null);
        }

        // ------------------------------------------------
        // Worker account status
        // ------------------------------------------------

        if (!worker.isActive()) {
            return response(HttpStatus.FORBIDDEN, false, "Worker account is inactive.", null);
        }

        if (!worker.isVerified()) {
            return response(HttpStatus.FORBIDDEN, false, "Worker account is not verified.", null);
        }

        // ------------------------------------------------
        // Request ID
        // ------------------------------------------------

        if (arrivalRequest.getRequestId() == null || arrivalRequest.getRequestId().isBlank()) {
            return response(HttpStatus.BAD_REQUEST, false, "Request ID is required.", null);
        }

        ObjectId requestId;

        try {

            requestId = new ObjectId(arrivalRequest.getRequestId().trim());

        } catch (IllegalArgumentException exception) {

            return response(HttpStatus.BAD_REQUEST, false, "Invalid request ID.", null);
        }

        // ------------------------------------------------
        // Find request
        // ------------------------------------------------

        ServiceRequest request = serviceRequestRepository.findById(requestId).orElse(null);

        if (request == null) {
            return response(HttpStatus.NOT_FOUND, false, "Service request not found.", null);
        }

        // ------------------------------------------------
        // Worker ownership
        // ------------------------------------------------

        if (request.getAcceptedWorkerId() == null
                || !request.getAcceptedWorkerId().equals(worker.getId())) {

            return response(HttpStatus.FORBIDDEN, false, "You are not assigned to this request.", null);
        }

        // ------------------------------------------------
        // Valid status
        // ------------------------------------------------

        boolean allowedStatus = request.getStatus() == ServiceRequestStatus.QUOTATION_ACCEPTED
                || request.getStatus() == ServiceRequestStatus.OTP_SENT;

        if (!allowedStatus) {

            return response(
                    HttpStatus.CONFLICT,
                    false,
                    "OTP cannot be generated for request status: " + request.getStatus(),
                    null
            );
        }

        // ------------------------------------------------
        // Prevent very fast repeated OTP generation
        // ------------------------------------------------

        if (request.getOtpSentAt() != null) {

            LocalDateTime now = LocalDateTime.now();

            long seconds = java.time.Duration.between(request.getOtpSentAt(), now).getSeconds();

            if (seconds < OTP_RESEND_SECONDS) {
                return response(HttpStatus.TOO_MANY_REQUESTS, false, "Please wait before requesting another OTP.", null);
            }
        }

        // =================================================
        // GENERATE OTP
        // =================================================

        String otp = generateOtp();
        LocalDateTime now = LocalDateTime.now();
        String otpHash = passwordEncoder.encode(otp);

        // =================================================
        // SAVE HASH
        // =================================================

        request.setWorkStartOtpHash(otpHash);
        request.setOtpSentAt(now);
        request.setOtpExpiryAt(now.plusMinutes(otpValidMinutes));
        request.setOtpAttempts(0);
        request.setOtpVerifiedAt(null);
        request.setStatus(ServiceRequestStatus.OTP_SENT);
        request.setUpdatedAt(now);

        serviceRequestRepository.save(request);

        // =================================================
        // SEND OTP
        // =================================================

        /*
         * A worker is standing at the door waiting for this code,
         * so SMS is the right channel here: it lands on the user's
         * lock screen instead of sitting unread in an inbox. Email
         * is kept as a fallback so delivery still works for users
         * who haven't been reachable by SMS, or before Twilio is
         * configured on a fresh deployment.
         */
        try {

            User user = userRepository.findByUserName(request.getUserName());

            boolean smsSent = false;

            if (user != null && user.getPhoneNumber() != null) {

                smsSent = smsService.sendSms(
                        user.getPhoneNumber(),
                        "WorkBridge: your OTP to start the work is "
                                + otp + ". Valid for "
                                + otpValidMinutes + " minutes."
                );
            }

            if (!smsSent) {
                serverToUserMail.sendWorkStartOtp(request, otp);
            }

        } catch (Exception exception) {

            /*
             * Remove the hash if delivery failed so an OTP that
             * was never delivered cannot later be used.
             */
            request.setWorkStartOtpHash(null);
            request.setOtpSentAt(null);
            request.setOtpExpiryAt(null);
            request.setOtpAttempts(0);
            request.setStatus(ServiceRequestStatus.QUOTATION_ACCEPTED);
            request.setUpdatedAt(LocalDateTime.now());

            serviceRequestRepository.save(request);

            return response(HttpStatus.INTERNAL_SERVER_ERROR, false, "OTP could not be sent.", null);
        }

        return response(HttpStatus.OK, true, "OTP sent successfully. It will expire in 10 minutes.", null);
    }


    // ====================================================
    // VERIFY OTP
    // ====================================================

    public ResponseEntity<ApiResponse<String>> verifyOtp(
            OtpVerificationRequest verificationRequest,
            String userName
    ) {

        if (verificationRequest == null) {
            return response(HttpStatus.BAD_REQUEST, false, "OTP verification data is required.", null);
        }

        if (userName == null || userName.isBlank()) {
            return response(HttpStatus.UNAUTHORIZED, false, "Authentication is required.", null);
        }

        // ------------------------------------------------
        // Find worker
        // ------------------------------------------------

        Worker worker = workerService.findByUsername(userName);

        if (worker == null) {
            return response(HttpStatus.NOT_FOUND, false, "Worker not found.", null);
        }

        if (!worker.isActive()) {
            return response(HttpStatus.FORBIDDEN, false, "Worker account is inactive.", null);
        }

        if (!worker.isVerified()) {
            return response(HttpStatus.FORBIDDEN, false, "Worker account is not verified.", null);
        }

        // ------------------------------------------------
        // Validate request ID
        // ------------------------------------------------

        if (verificationRequest.getRequestId() == null || verificationRequest.getRequestId().isBlank()) {
            return response(HttpStatus.BAD_REQUEST, false, "Request ID is required.", null);
        }

        ObjectId requestId;

        try {

            requestId = new ObjectId(verificationRequest.getRequestId().trim());

        } catch (IllegalArgumentException exception) {

            return response(HttpStatus.BAD_REQUEST, false, "Invalid request ID.", null);
        }

        // ------------------------------------------------
        // Validate OTP input
        // ------------------------------------------------

        if (verificationRequest.getOtp() == null || verificationRequest.getOtp().isBlank()) {
            return response(HttpStatus.BAD_REQUEST, false, "OTP is required.", null);
        }

        String enteredOtp = verificationRequest.getOtp().trim();

        /*
         * OTP must always be exactly six digits.
         */
        if (!enteredOtp.matches("\\d{6}")) {
            return response(HttpStatus.BAD_REQUEST, false, "OTP must contain exactly 6 digits.", null);
        }


        // ------------------------------------------------
        // Find request
        // ------------------------------------------------

        ServiceRequest request = serviceRequestRepository.findById(requestId).orElse(null);

        if (request == null) {
            return response(HttpStatus.NOT_FOUND, false, "Service request not found.", null);
        }

        // ------------------------------------------------
        // Worker ownership
        // ------------------------------------------------

        if (request.getAcceptedWorkerId() == null
                || !request.getAcceptedWorkerId().equals(worker.getId())) {

            return response(HttpStatus.FORBIDDEN, false, "You are not assigned to this request.", null);
        }

        // ------------------------------------------------
        // Already started
        // ------------------------------------------------

        if (request.getStatus() == ServiceRequestStatus.WORK_STARTED) {
            return response(HttpStatus.OK, true, "OTP is already verified. Work has started.", null);
        }

        // ------------------------------------------------
        // Correct status
        // ------------------------------------------------

        if (request.getStatus() != ServiceRequestStatus.OTP_SENT) {
            return response(HttpStatus.CONFLICT, false, "OTP has not been generated for this request.", null);
        }

        // ------------------------------------------------
        // OTP hash exists
        // ------------------------------------------------

        if (request.getWorkStartOtpHash() == null
                || request.getWorkStartOtpHash().isBlank()
                || request.getOtpExpiryAt() == null) {

            return response(HttpStatus.BAD_REQUEST, false, "No active OTP exists. Generate a new OTP.", null);
        }

        LocalDateTime now = LocalDateTime.now();

        // ------------------------------------------------
        // OTP expiry
        // ------------------------------------------------

        if (!now.isBefore(request.getOtpExpiryAt())) {

            clearExpiredOtp(request);

            return response(HttpStatus.GONE, false, "OTP has expired. Please request a new OTP.", null);
        }

        // ------------------------------------------------
        // Maximum verification attempts
        // ------------------------------------------------

        int attempts = request.getOtpAttempts() == null ? 0 : request.getOtpAttempts();

        if (attempts >= maxOtpAttempts) {

            clearExpiredOtp(request);

            return response(HttpStatus.TOO_MANY_REQUESTS, false, "Maximum OTP attempts exceeded. Request a new OTP.", null);
        }


        // =================================================
        // VERIFY HASH
        // =================================================

        boolean otpMatches = passwordEncoder.matches(enteredOtp, request.getWorkStartOtpHash());

        // ------------------------------------------------
        // Wrong OTP
        // ------------------------------------------------

        if (!otpMatches) {

            attempts++;

            /*
             * Keep the failed-attempt counter update simple.
             *
             * The successful transition below remains protected by
             * an atomic MongoDB operation.
             */
            request.setOtpAttempts(attempts);
            request.setUpdatedAt(LocalDateTime.now());

            if (attempts >= maxOtpAttempts) {

                log.warn(
                        "Arrival OTP locked out after {} failed attempts: requestId={}, workerUserName={}",
                        attempts,
                        request.getId(),
                        userName
                );

                clearExpiredOtp(request);

                return response(
                        HttpStatus.TOO_MANY_REQUESTS,
                        false,
                        "Invalid OTP. Maximum attempts exceeded. "
                                + "Request a new OTP.",
                        null
                );
            }

            serviceRequestRepository.save(request);

            int remainingAttempts = maxOtpAttempts - attempts;

            return response(
                    HttpStatus.BAD_REQUEST,
                    false,
                    "Invalid OTP. Remaining attempts: " + remainingAttempts,
                    null
            );
        }


        // =================================================
        // ATOMIC SUCCESSFUL VERIFICATION
        // =================================================

        Query query = new Query();

        query.addCriteria(
                Criteria.where("_id").is(requestId)
                        .and("acceptedWorkerId").is(worker.getId())
                        .and("status").is(ServiceRequestStatus.OTP_SENT)
                        .and("workStartOtpHash").is(request.getWorkStartOtpHash())
                        .and("otpExpiryAt").gt(now)
        );

        Update update = new Update();

        update.set("status", ServiceRequestStatus.WORK_STARTED);
        update.set("otpVerifiedAt", now);
        update.set("workStartedAt", now);
        update.set("updatedAt", now);

        /*
         * Remove the OTP hash after successful verification.
         * This prevents replay of the same OTP.
         */
        update.set("workStartOtpHash", null);
        update.set("otpExpiryAt", null);
        update.set("otpSentAt", null);
        update.set("otpAttempts", 0);

        ServiceRequest updatedRequest = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                ServiceRequest.class
        );

        if (updatedRequest == null) {
            return response(HttpStatus.CONFLICT, false, "OTP has already been used or is no longer valid.", null);
        }

        log.info(
                "Arrival OTP verified, work started: requestId={}, workerUserName={}",
                updatedRequest.getId(),
                userName
        );

        return response(HttpStatus.OK, true, "OTP verified successfully. Work can now start.", null);
    }


    // ====================================================
    // COMPLETE JOB
    // ====================================================

    public ResponseEntity<ApiResponse<String>> completeJob(
            WorkerArrivalRequest completeRequest,
            String userName
    ) {

        if (completeRequest == null) {
            return response(HttpStatus.BAD_REQUEST, false, "Completion data is required.", null);
        }

        Worker worker = workerService.findByUsername(userName);

        if (worker == null) {
            return response(HttpStatus.NOT_FOUND, false, "Worker not found.", null);
        }

        if (!worker.isActive()) {
            return response(HttpStatus.FORBIDDEN, false, "Worker account is inactive.", null);
        }

        if (!worker.isVerified()) {
            return response(HttpStatus.FORBIDDEN, false, "Worker account is not verified.", null);
        }

        if (completeRequest.getRequestId() == null || completeRequest.getRequestId().isBlank()) {
            return response(HttpStatus.BAD_REQUEST, false, "Request ID is required.", null);
        }

        ObjectId requestId;

        try {

            requestId = new ObjectId(completeRequest.getRequestId().trim());

        } catch (IllegalArgumentException exception) {

            return response(HttpStatus.BAD_REQUEST, false, "Invalid request ID.", null);
        }

        ServiceRequest request = serviceRequestRepository.findById(requestId).orElse(null);

        if (request == null) {
            return response(HttpStatus.NOT_FOUND, false, "Service request not found.", null);
        }

        // ------------------------------------------------
        // Worker ownership
        // ------------------------------------------------

        if (request.getAcceptedWorkerId() == null
                || !request.getAcceptedWorkerId().equals(worker.getId())) {

            return response(HttpStatus.FORBIDDEN, false, "You are not assigned to this request.", null);
        }

        // ------------------------------------------------
        // Already waiting for user
        // ------------------------------------------------

        if (request.getStatus() == ServiceRequestStatus.WORKER_COMPLETED) {
            return response(HttpStatus.OK, true, "Completion is already waiting for customer confirmation.", null);
        }

        // ------------------------------------------------
        // Already fully completed
        // ------------------------------------------------

        if (request.getStatus() == ServiceRequestStatus.COMPLETED) {
            return response(HttpStatus.OK, true, "This job is already completed.", null);
        }

        // ------------------------------------------------
        // Work must have started
        // ------------------------------------------------

        if (request.getStatus() != ServiceRequestStatus.WORK_STARTED) {
            return response(HttpStatus.CONFLICT, false, "The job cannot be completed before OTP verification.", null);
        }


        // ------------------------------------------------
        // Atomic completion
        // ------------------------------------------------

        LocalDateTime now = LocalDateTime.now();

        Query query = new Query();

        query.addCriteria(
                Criteria.where("_id").is(requestId)
                        .and("acceptedWorkerId").is(worker.getId())
                        .and("status").is(ServiceRequestStatus.WORK_STARTED)
        );

        Update update = new Update();

        update.set("status", ServiceRequestStatus.WORKER_COMPLETED);
        update.set("completedAt", now);
        update.set("updatedAt", now);

        ServiceRequest updatedRequest = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                ServiceRequest.class
        );

        if (updatedRequest == null) {
            return response(HttpStatus.CONFLICT, false, "This job has already been completed or changed.", null);
        }

        // ------------------------------------------------
        // User confirmation
        // ------------------------------------------------

        userNotificationDispatcher.notifyCompletionConfirmation(updatedRequest);

        log.info(
                "Worker marked job complete, awaiting customer confirmation: requestId={}, workerUserName={}",
                updatedRequest.getId(),
                userName
        );

        return response(HttpStatus.OK, true, "Work completion sent to the customer for confirmation.", null);
    }


    // ====================================================
    // GENERATE OTP
    // ====================================================

    private String generateOtp() {

        int otp = 100000 + secureRandom.nextInt(900000);

        return String.valueOf(otp);
    }


    // ====================================================
    // CLEAR EXPIRED OTP
    // ====================================================

    private void clearExpiredOtp(ServiceRequest request) {

        request.setWorkStartOtpHash(null);
        request.setOtpSentAt(null);
        request.setOtpExpiryAt(null);
        request.setOtpAttempts(0);
        request.setStatus(ServiceRequestStatus.QUOTATION_ACCEPTED);
        request.setUpdatedAt(LocalDateTime.now());

        serviceRequestRepository.save(request);
    }


    // ====================================================
    // COMMON RESPONSE
    // ====================================================

    private ResponseEntity<ApiResponse<String>> response(
            HttpStatus status,
            boolean success,
            String message,
            String data
    ) {

        return ResponseEntity.status(status).body(new ApiResponse<>(success, status.value(), message, data));
    }
}
