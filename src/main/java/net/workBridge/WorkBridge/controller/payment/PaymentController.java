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
    // SHOW CHECKOUT (creates/reuses the dummy payment order)
    // ====================================================

    /*
     * GET, not POST — this is a safe, idempotent "show me the payment
     * page for this request" action. CompletionService redirects here
     * (POST /completion/yes -> redirect:/payment/checkout?...) rather
     * than rendering the payment view directly, so refreshing this
     * page never re-submits the completion confirmation, and reusing
     * this same link later (e.g. after navigating away from the dummy
     * card form) just reuses the existing order instead of erroring out.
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
    // VERIFY PAYMENT (dummy checkout form posts card details
    // here; there is no real gateway behind this)
    // ====================================================

    @PostMapping("/verify")
    public String verify(
            @RequestParam("orderId") String orderId,
            @RequestParam("cardHolderName") String cardHolderName,
            @RequestParam("cardNumber") String cardNumber,
            @RequestParam("expiryMonth") String expiryMonth,
            @RequestParam("expiryYear") String expiryYear,
            @RequestParam("cvv") String cvv,
            Model model
    ) {

        String userName = getAuthenticatedUserName(model);

        if (userName == null) {
            return "error";
        }

        return paymentService.verifyPayment(
                orderId,
                cardHolderName,
                cardNumber,
                expiryMonth,
                expiryYear,
                cvv,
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
