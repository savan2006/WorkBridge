package net.workBridge.WorkBridge.service.payment;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
import net.workBridge.WorkBridge.service.user.UserNotificationDispatcher;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;

@Service
@Slf4j
public class PaymentService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    @Autowired
    private WorkerRepository workerRepository;


    @Autowired
    private UserRepository userRepository;


    @Autowired
    private WorkerNotificationDispatcher workerNotificationDispatcher;


    @Autowired
    private UserNotificationDispatcher userNotificationDispatcher;


    @Autowired
    private DummyPaymentOrderService orderCreationService;


    @Autowired
    private DummyPaymentVerificationService dummyPaymentVerificationService;


    // ====================================================
    // SHOW CHECKOUT (creates/reuses the dummy payment order)
    // ====================================================

    public String showCheckout(
            String requestId,
            String userName,
            Model model
    ) {

        if (requestId == null || requestId.isBlank()) {
            model.addAttribute("message", "Request ID is required.");
            return "error";
        }

        if (userName == null || userName.isBlank()) {
            model.addAttribute("message", "Authentication is required.");
            return "error";
        }

        String cleanUserName = userName.trim();

        ObjectId objectId;

        try {
            objectId = new ObjectId(requestId.trim());
        } catch (IllegalArgumentException exception) {
            model.addAttribute("message", "Invalid request ID.");
            return "error";
        }

        ServiceRequest request =
                serviceRequestRepository.findById(objectId).orElse(null);

        if (request == null) {
            model.addAttribute("message", "Request not found.");
            return "error";
        }

        if (request.getUserName() == null
                || !request.getUserName().equals(cleanUserName)) {

            model.addAttribute("message", "You are not allowed to pay for this request.");
            return "error";
        }

        /*
         * createOrder() itself throws IllegalStateException when the
         * request isn't PAYMENT_PENDING or is already paid, and safely
         * returns the *existing* order when one was already created —
         * that's what makes this GET endpoint safe to reload (e.g. the
         * user navigates away from the dummy card form and comes back)
         * instead of minting a duplicate order every time.
         */
        DummyPaymentOrderService.OrderCreationResult orderResult;

        try {

            orderResult = orderCreationService.createOrder(
                    objectId,
                    cleanUserName
            );

        } catch (SecurityException exception) {

            model.addAttribute("message", "You are not allowed to pay for this request.");
            return "error";

        } catch (IllegalArgumentException exception) {

            model.addAttribute("message", exception.getMessage());
            return "error";

        } catch (IllegalStateException exception) {

            model.addAttribute("message", exception.getMessage());
            return "error";

        } catch (Exception exception) {

            log.error(
                    "Unable to create dummy payment order for checkout page: requestId={}, userName={}",
                    requestId,
                    cleanUserName,
                    exception
            );

            model.addAttribute("message", "Unable to start payment. Please try again shortly.");
            return "error";
        }

        User user = userRepository.findByUserName(cleanUserName);

        model.addAttribute("requestId", request.getId().toHexString());
        model.addAttribute("serviceName", request.getServiceName());
        model.addAttribute("workerPrice", request.getWorkerPrice());
        model.addAttribute("platformCharge", request.getPlatformCharge());
        model.addAttribute("finalPrice", request.getFinalPrice());

        model.addAttribute("orderId", orderResult.orderId());
        model.addAttribute("amountInSmallestUnit", orderResult.amount());
        model.addAttribute("currency", orderResult.currency());

        model.addAttribute("prefillName", cleanUserName);
        model.addAttribute("prefillEmail", user == null ? "" : nullToEmpty(user.getEmail()));
        model.addAttribute("prefillContact", user == null ? "" : nullToEmpty(user.getPhoneNumber()));

        return "payment";
    }


    // ====================================================
    // VERIFY PAYMENT (dummy checkout form submission)
    // ====================================================

    @Transactional
    public String verifyPayment(
            String orderId,
            String cardHolderName,
            String cardNumber,
            String expiryMonth,
            String expiryYear,
            String cvv,
            String userName,
            Model model
    ) {

        if (userName == null || userName.isBlank()) {
            model.addAttribute("message", "Authentication is required.");
            return "error";
        }

        if (orderId == null || orderId.isBlank()
                || cardHolderName == null || cardHolderName.isBlank()
                || cardNumber == null || cardNumber.isBlank()
                || expiryMonth == null || expiryMonth.isBlank()
                || expiryYear == null || expiryYear.isBlank()
                || cvv == null || cvv.isBlank()) {

            model.addAttribute("message", "Incomplete card details. Please try again.");
            return "error";
        }

        String cleanUserName = userName.trim();
        String cleanOrderId = orderId.trim();

        /*
         * Scoping the lookup to (orderId, userName) together is the
         * ownership check — nobody can complete somebody else's
         * request just by knowing an order ID, and it doubles as the
         * "does this order even belong to a real pending request"
         * check in one query.
         */
        ServiceRequest request =
                serviceRequestRepository
                        .findByOrderIdAndUserName(cleanOrderId, cleanUserName)
                        .orElse(null);

        if (request == null) {
            model.addAttribute("message", "Payment request not found.");
            return "error";
        }

        if (request.getStatus() == ServiceRequestStatus.COMPLETED) {

            // Already verified (e.g. the user refreshed the callback page).
            model.addAttribute("requestId", request.getId().toHexString());
            model.addAttribute("serviceName", request.getServiceName());
            model.addAttribute("amount", request.getFinalPrice());
            return "rating";
        }

        DummyPaymentVerificationService.PaymentResult result;

        try {

            result = dummyPaymentVerificationService.completePayment(
                    request,
                    cardNumber.trim()
            );

        } catch (IllegalStateException exception) {

            model.addAttribute("message", exception.getMessage());
            return "error";

        } catch (IllegalArgumentException exception) {

            model.addAttribute("message", exception.getMessage());
            return "error";

        } catch (Exception exception) {

            log.error(
                    "Unexpected error verifying payment: requestId={}, orderId={}",
                    request.getId(),
                    cleanOrderId,
                    exception
            );

            model.addAttribute("message", "Unable to complete payment. Please contact support if money was deducted.");
            return "error";
        }

        if (!result.success()) {
            model.addAttribute("message", "Payment could not be verified.");
            return "error";
        }

        ServiceRequest completedRequest =
                serviceRequestRepository.findById(request.getId()).orElse(request);

        // =================================================
        // WORKER PAYMENT NOTIFICATION
        // =================================================

        Worker worker = null;

        if (completedRequest.getAcceptedWorkerId() != null) {

            worker = workerRepository
                    .findById(completedRequest.getAcceptedWorkerId())
                    .orElse(null);
        }

        // Fire-and-forget: payment/request state has already
        // succeeded, and nothing downstream waits on this.
        workerNotificationDispatcher.notifyPaymentSuccess(
                worker,
                completedRequest
        );

        // =================================================
        // USER RATING NUDGE
        // =================================================

        User completedRequestUser =
                userRepository.findByUserName(completedRequest.getUserName());

        userNotificationDispatcher.notifyRatingNudge(completedRequestUser);

        // =================================================
        // RATING PAGE
        // =================================================

        model.addAttribute("requestId", completedRequest.getId().toHexString());
        model.addAttribute("serviceName", completedRequest.getServiceName());
        model.addAttribute("amount", completedRequest.getFinalPrice());

        return "rating";
    }


    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
