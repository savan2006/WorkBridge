package net.workBridge.WorkBridge.controller.analytics.admin;

import net.workBridge.WorkBridge.service.analytics.admin.AdminExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminExportController {

    @Autowired
    private AdminExportService adminExportService;


    // ----------------------------------------------------
    // CSV
    // ----------------------------------------------------

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv() {

        byte[] file =
                adminExportService.exportCsv();


        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"workbridge-report.csv\""
                )
                .contentType(
                        MediaType.parseMediaType(
                                "text/csv"
                        )
                )
                .body(file);

    }


    // ----------------------------------------------------
    // Excel
    // ----------------------------------------------------

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportExcel()
            throws Exception {

        byte[] file =
                adminExportService.exportExcel();


        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"workbridge-report.xlsx\""
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .body(file);

    }


    // ----------------------------------------------------
    // PDF
    // ----------------------------------------------------

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf()
            throws Exception {

        byte[] file =
                adminExportService.exportPdf();


        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"workbridge-report.pdf\""
                )
                .contentType(
                        MediaType.APPLICATION_PDF
                )
                .body(file);

    }

}
