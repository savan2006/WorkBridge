package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Table;
import com.lowagie.text.Cell;
import com.lowagie.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;

@Service
public class AdminExportService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // CSV
    // ----------------------------------------------------

    public byte[] exportCsv() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        StringBuilder csv =
                new StringBuilder();


        csv.append(
                "Request ID,"
                        + "User,"
                        + "Service,"
                        + "Worker,"
                        + "Status,"
                        + "Worker Price,"
                        + "Platform Charge,"
                        + "Final Price,"
                        + "Payment Status,"
                        + "Created At\n"
        );


        for (ServiceRequest request : requests) {

            csv.append(
                    escape(request.getId())
            ).append(",");

            csv.append(
                    escape(request.getUserName())
            ).append(",");

            csv.append(
                    escape(request.getServiceName())
            ).append(",");

            csv.append(
                    escape(request.getWorkerName())
            ).append(",");

            csv.append(
                    escape(request.getStatus())
            ).append(",");

            csv.append(
                    escape(request.getWorkerPrice())
            ).append(",");

            csv.append(
                    escape(request.getPlatformCharge())
            ).append(",");

            csv.append(
                    escape(request.getFinalPrice())
            ).append(",");

            csv.append(
                    escape(request.getPaymentStatus())
            ).append(",");

            csv.append(
                    escape(request.getCreatedAt())
            ).append("\n");

        }


        return csv.toString()
                .getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                );

    }


    // ----------------------------------------------------
    // Excel
    // ----------------------------------------------------

    public byte[] exportExcel()
            throws Exception {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        Workbook workbook =
                new XSSFWorkbook();


        Sheet sheet =
                workbook.createSheet(
                        "Service Requests"
                );


        // ------------------------------------------------
        // Header
        // ------------------------------------------------

        Row header =
                sheet.createRow(0);


        String[] headers = {

                "Request ID",
                "User",
                "Service",
                "Worker",
                "Status",
                "Worker Price",
                "Platform Charge",
                "Final Price",
                "Payment Status",
                "Created At"

        };


        for (int i = 0;
             i < headers.length;
             i++) {

            header.createCell(i)
                    .setCellValue(
                            headers[i]
                    );

        }


        // ------------------------------------------------
        // Data
        // ------------------------------------------------

        int rowNumber = 1;


        for (ServiceRequest request :
                requests) {

            Row row =
                    sheet.createRow(
                            rowNumber++
                    );


            row.createCell(0)
                    .setCellValue(
                            value(request.getId())
                    );

            row.createCell(1)
                    .setCellValue(
                            value(request.getUserName())
                    );

            row.createCell(2)
                    .setCellValue(
                            value(request.getServiceName())
                    );

            row.createCell(3)
                    .setCellValue(
                            value(request.getWorkerName())
                    );

            row.createCell(4)
                    .setCellValue(
                            value(request.getStatus())
                    );

            row.createCell(5)
                    .setCellValue(
                            number(
                                    request.getWorkerPrice()
                            )
                    );

            row.createCell(6)
                    .setCellValue(
                            number(
                                    request.getPlatformCharge()
                            )
                    );

            row.createCell(7)
                    .setCellValue(
                            number(
                                    request.getFinalPrice()
                            )
                    );

            row.createCell(8)
                    .setCellValue(
                            value(
                                    request.getPaymentStatus()
                            )
                    );

            row.createCell(9)
                    .setCellValue(
                            value(
                                    request.getCreatedAt()
                            )
                    );

        }


        // ------------------------------------------------
        // Auto Size
        // ------------------------------------------------

        for (int i = 0;
             i < headers.length;
             i++) {

            sheet.autoSizeColumn(i);

        }


        ByteArrayOutputStream output =
                new ByteArrayOutputStream();


        workbook.write(output);

        workbook.close();


        return output.toByteArray();

    }


    // ----------------------------------------------------
    // PDF
    // ----------------------------------------------------

    public byte[] exportPdf()
            throws Exception {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        ByteArrayOutputStream output =
                new ByteArrayOutputStream();


        Document document =
                new Document();


        PdfWriter.getInstance(
                document,
                output
        );


        document.open();


        document.add(
                new Paragraph(
                        "WorkBridge Service Request Report"
                )
        );


        document.add(
                new Paragraph(
                        " "
                )
        );


        Table table =
                new Table(7);


        // ------------------------------------------------
        // Header
        // ------------------------------------------------

        table.addCell(
                new Cell("Request ID")
        );

        table.addCell(
                new Cell("User")
        );

        table.addCell(
                new Cell("Service")
        );

        table.addCell(
                new Cell("Worker")
        );

        table.addCell(
                new Cell("Status")
        );

        table.addCell(
                new Cell("Final Price")
        );

        table.addCell(
                new Cell("Payment")
        );


        // ------------------------------------------------
        // Data
        // ------------------------------------------------

        for (ServiceRequest request :
                requests) {

            table.addCell(
                    value(request.getId())
            );

            table.addCell(
                    value(request.getUserName())
            );

            table.addCell(
                    value(request.getServiceName())
            );

            table.addCell(
                    value(request.getWorkerName())
            );

            table.addCell(
                    value(request.getStatus())
            );

            table.addCell(
                    value(request.getFinalPrice())
            );

            table.addCell(
                    value(request.getPaymentStatus())
            );

        }


        document.add(table);

        document.close();


        return output.toByteArray();

    }


    // ----------------------------------------------------
    // Helpers
    // ----------------------------------------------------

    private String escape(
            Object value
    ) {

        if (value == null) {

            return "";

        }


        String text =
                String.valueOf(value);


        text =
                text.replace(
                        "\"",
                        "\"\""
                );


        if (text.contains(",") ||
                text.contains("\"") ||
                text.contains("\n")) {

            return "\"" +
                    text +
                    "\"";

        }


        return text;

    }


    private String value(
            Object value
    ) {

        if (value == null) {

            return "";

        }

        return String.valueOf(value);

    }


    private double number(
            Double value
    ) {

        if (value == null) {

            return 0.0;

        }

        return value;

    }

}
