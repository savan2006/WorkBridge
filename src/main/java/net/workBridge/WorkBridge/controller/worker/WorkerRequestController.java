package net.workBridge.WorkBridge.controller.worker;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.worker.WorkerServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

    // Same properties WorkerServiceRequest reads — see the comment
    // there for why these exist. This is a duplicate, defensive
    // check at the controller boundary before the real business
    // logic runs; both need to agree on the same bounds.
    @Value("${workbridge.pricing.min-service-price:0}")
    private double minServicePrice;

    @Value("${workbridge.pricing.max-service-price:1000000}")
    private double maxServicePrice;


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
                || price <= 0.0 || price < minServicePrice || price > maxServicePrice) {

            log.warn("Rejected /request/sendQuotation: invalid price={}", price);

            model.addAttribute("message", "Please enter a valid quotation price.");
            return "error";
        }

        double normalizedPrice =
                net.workBridge.WorkBridge.util.MathUtils.round2(price);

        if (!Double.isFinite(normalizedPrice) || normalizedPrice <= 0.0) {

            log.warn("Rejected /request/sendQuotation: invalid normalized price={}", normalizedPrice);

            model.addAttribute("message", "Please enter a valid quotation price.");
            return "error";
        }

        return workerServiceRequest.sendQuotation(token.trim(), normalizedPrice, model);
    }
}
