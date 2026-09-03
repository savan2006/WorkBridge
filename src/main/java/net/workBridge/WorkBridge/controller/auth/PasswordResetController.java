package net.workBridge.WorkBridge.controller.auth;

import net.workBridge.WorkBridge.service.auth.PasswordResetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/*
 * These are the pages a person lands on after clicking a "reset
 * your password" email link — same pattern as CompletionController
 * and QuotationController (a @Controller returning Thymeleaf view
 * names, not a @RestController). No authentication is required to
 * reach any of these; the reset token itself is what proves who
 * the caller is.
 */
@Controller
@RequestMapping("/auth")
public class PasswordResetController {

    @Autowired
    private PasswordResetService passwordResetService;


    // ====================================================
    // SHOW FORGOT PASSWORD FORM
    // ====================================================

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "forgotPassword";
    }


    // ====================================================
    // SUBMIT FORGOT PASSWORD
    // ====================================================

    @PostMapping("/forgot-password")
    public String submitForgotPassword(
            @RequestParam String email,
            Model model
    ) {

        // requestReset() intentionally behaves identically whether
        // or not the email matches an account — always show the
        // same confirmation page either way, so this page can't be
        // used to find out which emails are registered.
        passwordResetService.requestReset(email);

        return "forgotPasswordSent";
    }


    // ====================================================
    // SHOW RESET PASSWORD FORM
    // ====================================================

    @GetMapping("/reset-password")
    public String showResetPasswordForm(
            @RequestParam String token,
            Model model
    ) {

        model.addAttribute("token", token);

        return "resetPassword";
    }


    // ====================================================
    // SUBMIT RESET PASSWORD
    // ====================================================

    @PostMapping("/reset-password")
    public String submitResetPassword(
            @RequestParam String token,
            @RequestParam String newPassword,
            Model model
    ) {

        boolean success =
                passwordResetService.resetPassword(token, newPassword);

        if (!success) {

            model.addAttribute(
                    "message",
                    "This reset link is invalid or has expired. "
                            + "Please request a new one."
            );

            return "error";
        }

        return "passwordResetSuccess";
    }
}
