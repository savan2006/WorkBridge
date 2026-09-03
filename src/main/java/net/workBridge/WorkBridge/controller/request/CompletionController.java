package net.workBridge.WorkBridge.controller.request;

import net.workBridge.WorkBridge.service.request.CompletionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/completion")
public class CompletionController {

    @Autowired
    private CompletionService completionService;


    // ====================================================
    // SHOW COMPLETION CONFIRMATION
    // ====================================================

    @GetMapping("/yes")
    public String showYesConfirmation(
            @RequestParam String token,
            Model model
    ) {

        return completionService.showConfirmation(
                token,
                model
        );
    }


    // ====================================================
    // CONFIRM COMPLETION
    // ====================================================

    @PostMapping("/yes")
    public String confirmCompletion(
            @RequestParam String token,
            Model model
    ) {

        return completionService.confirmCompletion(
                token,
                model
        );
    }


    // ====================================================
    // SHOW REJECTION CONFIRMATION
    // ====================================================

    @GetMapping("/no")
    public String showNoConfirmation(
            @RequestParam String token,
            Model model
    ) {

        return completionService.showConfirmation(
                token,
                model
        );
    }


    // ====================================================
    // REJECT COMPLETION
    // ====================================================

    @PostMapping("/no")
    public String rejectCompletion(
            @RequestParam String token,
            Model model
    ) {

        return completionService.rejectCompletion(
                token,
                model
        );
    }
}
