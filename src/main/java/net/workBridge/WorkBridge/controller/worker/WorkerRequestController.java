package net.workBridge.WorkBridge.controller.worker;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.worker.WorkerServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/request")
@Slf4j
public class WorkerRequestController {

    @Autowired
    private WorkerServiceRequest workerServiceRequest;


    // ====================================================
    // SHOW WORK REQUEST
    // ====================================================

    @GetMapping("/accept")
    public String showRequest(@RequestParam String token, Model model) {

        if (token == null || token.isBlank()) {

            log.warn("Rejected /request/accept (GET): blank token.");

            model.addAttribute("message", "Invalid request token.");
            return "error";
        }

        return workerServiceRequest.showRequest(token.trim(), model);
    }


    // ====================================================
    // ACCEPT WORK REQUEST
    // ====================================================

    @PostMapping("/accept")
    public String acceptRequest(@RequestParam String token, Model model) {

        if (token == null || token.isBlank()) {

            log.warn("Rejected /request/accept (POST): blank token.");

            model.addAttribute("message", "Invalid request token.");
            return "error";
        }

        return workerServiceRequest.acceptRequest(token.trim(), model);
    }


    // ====================================================
    // SEND QUOTATION
    // ====================================================

    @PostMapping("/sendQuotation")
    public String sendQuotation(
            @RequestParam String token,
            @RequestParam Double price,
            Model model
    ) {

        if (token == null || token.isBlank()) {

            log.warn("Rejected /request/sendQuotation: blank token.");

            model.addAttribute("message", "Invalid request token.");
            return "error";
        }

        if (price == null || !Double.isFinite(price)
                || price <= 0.0 || price > 1_000_000.00) {

            log.warn("Rejected /request/sendQuotation: invalid price={}", price);

            model.addAttribute("message", "Please enter a valid quotation price.");
            return "error";
        }

        double normalizedPrice = Math.round(price * 100.0) / 100.0;

        if (!Double.isFinite(normalizedPrice) || normalizedPrice <= 0.0) {

            log.warn("Rejected /request/sendQuotation: invalid normalized price={}", normalizedPrice);

            model.addAttribute("message", "Please enter a valid quotation price.");
            return "error";
        }

        return workerServiceRequest.sendQuotation(token.trim(), normalizedPrice, model);
    }
}
