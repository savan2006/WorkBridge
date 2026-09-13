package net.workBridge.WorkBridge.controller.payment;

import net.workBridge.WorkBridge.service.payment.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;


    // ====================================================
    // SHOW CHECKOUT (creates/reuses the Razorpay order)
    // ====================================================

    /*
     * GET, not POST — this is a safe, idempotent "show me the payment
     * page for this request" action. CompletionService redirects here
     * (POST /completion/yes -> redirect:/payment/checkout?...) rather
     * than rendering the payment view directly, so refreshing this
     * page never re-submits the completion confirmation, and reusing
     * this same link later (e.g. after closing the Razorpay popup)
     * just reuses the existing order instead of erroring out.
     */
    @GetMapping("/checkout")
    public String checkout(
            @RequestParam String requestId,
            Model model
    ) {

        String userName = getAuthenticatedUserName(model);

        if (userName == null) {
            return "error";
        }

        return paymentService.showCheckout(
                requestId,
                userName,
                model
        );
    }


    // ====================================================
    // VERIFY PAYMENT (Razorpay checkout.js success handler
    // posts here with the payment/order id + signature)
    // ====================================================

    @PostMapping("/verify")
    public String verify(
            @RequestParam("razorpay_order_id") String razorpayOrderId,
            @RequestParam("razorpay_payment_id") String razorpayPaymentId,
            @RequestParam("razorpay_signature") String razorpaySignature,
            Model model
    ) {

        String userName = getAuthenticatedUserName(model);

        if (userName == null) {
            return "error";
        }

        return paymentService.verifyPayment(
                razorpayOrderId,
                razorpayPaymentId,
                razorpaySignature,
                userName,
                model
        );
    }


    // ====================================================
    // AUTHENTICATED USERNAME
    // ====================================================

    /*
     * Returns null (with a model message set) instead of throwing —
     * matching QuotationController/CompletionController. This is a
     * plain Thymeleaf @Controller, not a @RestController, but
     * GlobalExceptionHandler is a @RestControllerAdvice that applies
     * application-wide: an uncaught exception here would get turned
     * into a raw JSON ApiResponse body instead of rendering the
     * branded "error" HTML page every other view in this flow uses.
     */
    private String getAuthenticatedUserName(Model model) {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            model.addAttribute("message", "Please login to continue.");
            return null;
        }

        return authentication.getName();
    }
}
