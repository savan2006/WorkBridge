package net.workBridge.WorkBridge.controller.request;

import net.workBridge.WorkBridge.service.user.UserQuotationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/quotation")
public class QuotationController {

    @Autowired
    private UserQuotationService userQuotationService;


    // ====================================================
    // SHOW ACCEPT QUOTATION PAGE
    // ====================================================

    @GetMapping("/accept")
    public String showAcceptPage(
            @RequestParam String requestId,
            Model model
    ) {

        String userName =
                getAuthenticatedUserName(
                        model
                );


        if (userName == null) {

            return "error";
        }


        return userQuotationService.showQuotationConfirmation(
                requestId,
                userName,
                "accept",
                model
        );
    }


    // ====================================================
    // ACCEPT QUOTATION
    // ====================================================

    @PostMapping("/accept")
    public String acceptQuotation(
            @RequestParam String requestId,
            Model model
    ) {

        String userName =
                getAuthenticatedUserName(
                        model
                );


        if (userName == null) {

            return "error";
        }


        return userQuotationService.acceptQuotation(
                requestId,
                userName,
                model
        );
    }


    // ====================================================
    // SHOW REJECT QUOTATION PAGE
    // ====================================================

    @GetMapping("/reject")
    public String showRejectPage(
            @RequestParam String requestId,
            Model model
    ) {

        String userName =
                getAuthenticatedUserName(
                        model
                );


        if (userName == null) {

            return "error";
        }


        return userQuotationService.showQuotationConfirmation(
                requestId,
                userName,
                "reject",
                model
        );
    }


    // ====================================================
    // REJECT QUOTATION
    // ====================================================

    @PostMapping("/reject")
    public String rejectQuotation(
            @RequestParam String requestId,
            Model model
    ) {

        String userName =
                getAuthenticatedUserName(
                        model
                );


        if (userName == null) {

            return "error";
        }


        return userQuotationService.rejectQuotation(
                requestId,
                userName,
                model
        );
    }


    // ====================================================
    // AUTHENTICATED USERNAME
    // ====================================================

    private String getAuthenticatedUserName(
            Model model
    ) {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();


        if (authentication == null ||
                !authentication.isAuthenticated()) {

            model.addAttribute(
                    "message",
                    "Please login to continue."
            );


            return null;
        }


        return authentication.getName();
    }
}
