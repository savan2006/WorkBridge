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
    // PAY NOW
    // ====================================================

    @PostMapping("/pay")
    public String payNow(
            @RequestParam String requestId,
            Model model
    ) {

        String userName =
                getAuthenticatedUserName();

        return paymentService.pay(
                requestId,
                userName,
                model
        );
    }


    // ====================================================
    // AUTHENTICATED USERNAME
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
}
