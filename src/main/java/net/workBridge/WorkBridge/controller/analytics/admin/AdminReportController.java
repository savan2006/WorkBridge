package net.workBridge.WorkBridge.controller.analytics.admin;

import net.workBridge.WorkBridge.service.analytics.admin.AdminReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;

@RestController
@RequestMapping("/admin")
public class AdminReportController {

    @Autowired
    private AdminReportService adminReportService;


    // ----------------------------------------------------
    // Revenue Report
    // ----------------------------------------------------

    @GetMapping("/reports/revenue")
    public ResponseEntity<String> getRevenueReport() {

        return createCsvResponse(
                "revenue-report.csv",
                adminReportService.generateRevenueReport()
        );

    }


    // ----------------------------------------------------
    // Worker Report
    // ----------------------------------------------------

    @GetMapping("/reports/workers")
    public ResponseEntity<String> getWorkerReport() {

        return createCsvResponse(
                "worker-report.csv",
                adminReportService.generateWorkerReport()
        );

    }


    // ----------------------------------------------------
    // User Report
    // ----------------------------------------------------

    @GetMapping("/reports/users")
    public ResponseEntity<String> getUserReport() {

        return createCsvResponse(
                "user-report.csv",
                adminReportService.generateUserReport()
        );

    }


    // ----------------------------------------------------
    // Request Report
    // ----------------------------------------------------

    @GetMapping("/reports/requests")
    public ResponseEntity<String> getRequestReport() {

        return createCsvResponse(
                "request-report.csv",
                adminReportService.generateRequestReport()
        );

    }


    // ----------------------------------------------------
    // Payment Report
    // ----------------------------------------------------

    @GetMapping("/reports/payments")
    public ResponseEntity<String> getPaymentReport() {

        return createCsvResponse(
                "payment-report.csv",
                adminReportService.generatePaymentReport()
        );

    }


    // ----------------------------------------------------
    // Rating Report
    // ----------------------------------------------------

    @GetMapping("/reports/ratings")
    public ResponseEntity<String> getRatingReport() {

        return createCsvResponse(
                "rating-report.csv",
                adminReportService.generateRatingReport()
        );

    }


    // ----------------------------------------------------
    // Service Report
    // ----------------------------------------------------

    @GetMapping("/reports/services")
    public ResponseEntity<String> getServiceReport() {

        return createCsvResponse(
                "service-report.csv",
                adminReportService.generateServiceReport()
        );

    }


    // ----------------------------------------------------
    // Common CSV Response
    // ----------------------------------------------------

    private ResponseEntity<String> createCsvResponse(
            String fileName,
            String content
    ) {

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" +
                                fileName +
                                "\""
                )
                .contentType(
                        MediaType.parseMediaType(
                                "text/csv"
                        )
                )
                .body(content);

    }

}
