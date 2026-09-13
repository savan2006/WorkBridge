package net.workBridge.WorkBridge.service.worker;

import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.worker.WorkerNotification;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.worker.enums.WorkerNotificationStatus;
import net.workBridge.WorkBridge.service.notification.mail.ServerToUserMail;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerNotificationRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import net.workBridge.WorkBridge.security.TokenHashService;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;

import java.time.LocalDateTime;
import java.util.Optional;
import net.workBridge.WorkBridge.service.request.ServiceRequestService;

@Service
@Slf4j
public class WorkerServiceRequest {

    private static final long TOKEN_VALID_HOURS = 24;

    /*
     * Configurable via workbridge.pricing.* (WORKBRIDGE_MIN_SERVICE_PRICE /
     * WORKBRIDGE_MAX_SERVICE_PRICE / WORKBRIDGE_PLATFORM_CHARGE_PERCENT)
     * — these were documented in .env.example but silently had no
     * effect: this class hardcoded its own values (10% charge, no
     * real minimum, max of 1,000,000 — the documented max was
     * 100,000, a full 10x different from what was actually
     * enforced). Defaults here match the previous hardcoded
     * behavior exactly, so leaving these unset changes nothing.
     */
    @Value("${workbridge.pricing.min-service-price:0}")
    private double minServicePrice;

    @Value("${workbridge.pricing.max-service-price:1000000}")
    private double maxServicePrice;

    @Value("${workbridge.pricing.platform-charge-percent:10}")
    private double platformChargePercent;


    @Autowired
    private WorkerNotificationRepository
            workerNotificationRepository;


    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    @Autowired
    private MongoTemplate
            mongoTemplate;


    @Autowired
    private ServerToUserMail
            serverToUserMail;


    @Autowired
    private WorkerRepository
            workerRepository;


    @Autowired
    private ServiceRequestService
            serviceRequestService;


    @Autowired
    private TokenHashService
            tokenHashService;


    // ====================================================
    // SHOW REQUEST
    // ====================================================

    public String showRequest(String token, Model model) {

        WorkerNotification notification = findValidNotification(token, model);

        if (notification == null) {
            return "error";
        }

        Worker worker = workerRepository.findById(notification.getWorkerId()).orElse(null);

        if (worker == null) {
            model.addAttribute("message", "Worker account not found.");
            return "error";
        }

        if (!worker.isActive()) {
            model.addAttribute("message", "Worker account is inactive.");
            return "error";
        }

        if (!worker.isVerified()) {
            model.addAttribute("message", "Worker account is not verified.");
            return "error";
        }

        if (!worker.isAvailable()) {
            model.addAttribute("message", "Worker is no longer available.");
            return "error";
        }

        ServiceRequest request = serviceRequestRepository
                .findById(notification.getServiceRequestId())
                .orElse(null);

        if (request == null) {
            model.addAttribute("message", "Service request not found.");
            return "error";
        }

        try {

            serviceRequestService.validateWorkerForRequest(request, worker);

        } catch (RuntimeException exception) {

            model.addAttribute("message", exception.getMessage());
            return "error";
        }

        model.addAttribute("token", token);
        model.addAttribute("serviceName", request.getServiceName());
        model.addAttribute("description", request.getDescription());
        model.addAttribute("city", worker.getCity());
        model.addAttribute("profession", worker.getProfession());

        return "workerRequestConfirmation";
    }


    // ====================================================
    // ACCEPT REQUEST
    // ====================================================

    @Transactional
    public String acceptRequest(String token, Model model) {

        if (token == null || token.isBlank()) {
            model.addAttribute("message", "Invalid request token.");
            return "error";
        }

        String cleanToken = token.trim();
        String tokenHash = tokenHashService.hash(cleanToken);

        WorkerNotification notification = workerNotificationRepository
                .findByTokenHash(tokenHash)
                .orElse(null);

        if (notification == null) {
            model.addAttribute("message", "Invalid or expired link.");
            return "error";
        }

        if (notification.getStatus() != WorkerNotificationStatus.SENT) {
            model.addAttribute("message", "This request is no longer available.");
            return "error";
        }

        LocalDateTime now = LocalDateTime.now();

        if (notification.getSentAt() == null
                || !notification.getSentAt().plusHours(TOKEN_VALID_HOURS).isAfter(now)) {

            markNotificationExpired(notification, now);

            model.addAttribute("message", "This request link has expired.");
            return "error";
        }

        // =================================================
        // FIND WORKER
        // =================================================

        Worker worker = workerRepository.findById(notification.getWorkerId()).orElse(null);

        if (worker == null) {
            model.addAttribute("message", "Worker account not found.");
            return "error";
        }

        if (!worker.isActive()) {
            model.addAttribute("message", "Worker account is inactive.");
            return "error";
        }

        if (!worker.isVerified()) {
            model.addAttribute("message", "Worker account is not verified.");
            return "error";
        }

        if (!worker.isAvailable()) {
            model.addAttribute("message", "Worker is no longer available.");
            return "error";
        }

        // =================================================
        // FIND REQUEST
        // =================================================

        ServiceRequest existingRequest = serviceRequestRepository
                .findById(notification.getServiceRequestId())
                .orElse(null);

        if (existingRequest == null) {

            markNotificationExpired(notification, now);

            model.addAttribute("message", "Service request not found.");
            return "error";
        }

        try {

            serviceRequestService.validateWorkerForRequest(existingRequest, worker);

        } catch (RuntimeException exception) {

            model.addAttribute("message", exception.getMessage());
            return "error";
        }

        // =================================================
        // ATOMIC REQUEST ACCEPTANCE
        // =================================================

        Query requestQuery = new Query();

        requestQuery.addCriteria(
                Criteria.where("_id").is(notification.getServiceRequestId())
                        .and("status").is(ServiceRequestStatus.PENDING)
                        .and("acceptedWorkerId").is(null)
        );

        Update requestUpdate = new Update()
                .set("status", ServiceRequestStatus.ACCEPTED)
                .set("acceptedWorkerId", worker.getId())
                .set("workerName", worker.getUserName())
                .set("acceptedAt", now)
                .set("updatedAt", now);

        ServiceRequest request = mongoTemplate.findAndModify(
                requestQuery,
                requestUpdate,
                FindAndModifyOptions.options().returnNew(true),
                ServiceRequest.class
        );

        if (request == null) {

            log.info(
                    "Worker userName={} lost the race to accept requestId={} - already taken.",
                    worker.getUserName(),
                    notification.getServiceRequestId()
            );

            markNotificationExpired(notification, now);

            model.addAttribute("message", "Sorry! Another worker has already accepted this request.");
            return "error";
        }

        log.info(
                "Worker userName={} accepted requestId={}",
                worker.getUserName(),
                request.getId()
        );

        // =================================================
        // ATOMIC WORKER → BUSY
        // =================================================

        Query workerQuery = new Query();

        workerQuery.addCriteria(
                Criteria.where("_id").is(worker.getId())
                        .and("active").is(true)
                        .and("verified").is(true)
                        .and("available").is(true)
        );

        Update workerUpdate = new Update()
                .set("available", false)
                .set("updatedAt", now);

        Worker updatedWorker = mongoTemplate.findAndModify(
                workerQuery,
                workerUpdate,
                FindAndModifyOptions.options().returnNew(true),
                Worker.class
        );

        if (updatedWorker == null) {

            // --------------------------------------------
            // Roll back request acceptance
            // --------------------------------------------

            Query rollbackQuery = new Query(
                    new Criteria().andOperator(
                            Criteria.where("_id").is(request.getId()),
                            Criteria.where("status").is(ServiceRequestStatus.ACCEPTED),
                            Criteria.where("acceptedWorkerId").is(worker.getId())
                    )
            );

            Update rollbackUpdate = new Update()
                    .set("status", ServiceRequestStatus.PENDING)
                    .unset("acceptedWorkerId")
                    .unset("workerName")
                    .unset("acceptedAt")
                    .set("updatedAt", LocalDateTime.now());

            mongoTemplate.updateFirst(rollbackQuery, rollbackUpdate, ServiceRequest.class);

            throw new IllegalStateException("Worker is no longer available.");
        }

        // =================================================
        // NOTIFICATION → ACCEPTED
        // =================================================

        notification.setStatus(WorkerNotificationStatus.ACCEPTED);
        notification.setAcceptedAt(now);

        workerNotificationRepository.save(notification);

        // =================================================
        // QUOTATION PAGE
        // =================================================

        model.addAttribute("token", cleanToken);
        model.addAttribute("serviceName", request.getServiceName());
        model.addAttribute("description", request.getDescription());

        return "quotation";
    }


    // ====================================================
    // SEND QUOTATION
    // ====================================================

    public String sendQuotation(String token, Double price, Model model) {

        if (token == null || token.isBlank()) {
            model.addAttribute("message", "Invalid token.");
            return "error";
        }

        if (price == null || !Double.isFinite(price) || price <= 0.0
                || price < minServicePrice || price > maxServicePrice) {
            model.addAttribute("message", "Please enter a valid quotation price.");
            return "error";
        }

        String cleanToken = token.trim();
        String tokenHash = tokenHashService.hash(cleanToken);

        WorkerNotification notification = workerNotificationRepository
                .findByTokenHash(tokenHash)
                .orElse(null);

        if (notification == null) {
            model.addAttribute("message", "Invalid or expired token.");
            return "error";
        }

        if (notification.getStatus() != WorkerNotificationStatus.ACCEPTED) {
            model.addAttribute("message", "You cannot send a quotation for this request.");
            return "error";
        }

        LocalDateTime now = LocalDateTime.now();

        if (notification.getSentAt() == null
                || !notification.getSentAt().plusHours(TOKEN_VALID_HOURS).isAfter(now)) {
            model.addAttribute("message", "This request link has expired.");
            return "error";
        }

        ServiceRequest request = serviceRequestRepository
                .findById(notification.getServiceRequestId())
                .orElse(null);

        if (request == null) {
            model.addAttribute("message", "Service request not found.");
            return "error";
        }

        if (request.getStatus() != ServiceRequestStatus.ACCEPTED) {
            model.addAttribute("message", "Quotation cannot be sent at this stage.");
            return "error";
        }

        if (request.getAcceptedWorkerId() == null
                || !request.getAcceptedWorkerId().equals(notification.getWorkerId())) {
            model.addAttribute("message", "You are not authorized to send this quotation.");
            return "error";
        }

        Worker worker = workerRepository.findById(notification.getWorkerId()).orElse(null);

        if (worker == null) {
            model.addAttribute("message", "Worker account not found.");
            return "error";
        }

        if (!worker.isActive() || !worker.isVerified()) {
            model.addAttribute("message", "Worker account is not active or verified.");
            return "error";
        }

        // =================================================
        // QUOTATION CALCULATION
        // =================================================

        double normalizedPrice = net.workBridge.WorkBridge.util.MathUtils.round2(price);
        double platformCharge = net.workBridge.WorkBridge.util.MathUtils.round2(normalizedPrice * (platformChargePercent / 100.0));
        double finalPrice = net.workBridge.WorkBridge.util.MathUtils.round2(normalizedPrice + platformCharge);

        request.setWorkerName(worker.getUserName());
        request.setWorkerPrice(normalizedPrice);
        request.setPlatformCharge(platformCharge);
        request.setFinalPrice(finalPrice);
        request.setStatus(ServiceRequestStatus.QUOTATION_SENT);
        request.setUpdatedAt(now);

        serviceRequestRepository.save(request);

        serverToUserMail.sendQuotation(request);

        model.addAttribute("message", "Quotation sent successfully.");

        return "quotationSuccess";
    }


    // ====================================================
    // FIND VALID NOTIFICATION
    // ====================================================

    private WorkerNotification findValidNotification(String token, Model model) {

        if (token == null || token.isBlank()) {
            model.addAttribute("message", "Invalid request token.");
            return null;
        }

        String tokenHash = tokenHashService.hash(token.trim());

        Optional<WorkerNotification> notificationOptional =
                workerNotificationRepository.findByTokenHash(tokenHash);

        if (notificationOptional.isEmpty()) {
            model.addAttribute("message", "Invalid or expired link.");
            return null;
        }

        WorkerNotification notification = notificationOptional.get();

        if (notification.getStatus() != WorkerNotificationStatus.SENT) {
            model.addAttribute("message", "This request is no longer available.");
            return null;
        }

        LocalDateTime now = LocalDateTime.now();

        if (notification.getSentAt() == null
                || !notification.getSentAt().plusHours(TOKEN_VALID_HOURS).isAfter(now)) {

            markNotificationExpired(notification, now);

            model.addAttribute("message", "This request link has expired.");
            return null;
        }

        return notification;
    }


    // ====================================================
    // MARK EXPIRED
    // ====================================================

    private void markNotificationExpired(WorkerNotification notification, LocalDateTime now) {

        notification.setStatus(WorkerNotificationStatus.EXPIRED);
        notification.setExpiredAt(now);

        workerNotificationRepository.save(notification);
    }
}
