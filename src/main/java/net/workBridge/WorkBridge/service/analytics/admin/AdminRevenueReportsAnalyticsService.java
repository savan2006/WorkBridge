package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminRevenueReportsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.service.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.HashMap;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
public class AdminRevenueReportsAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;
    @Autowired
    private UserService userService;


    // ----------------------------------------------------
    // Revenue Reports
    // ----------------------------------------------------

    public AdminRevenueReportsResponse getRevenueReports() {

        AdminRevenueReportsResponse response =
                new AdminRevenueReportsResponse();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Double> revenueByMonth =
                new TreeMap<>();

        Map<String, Double> revenueByService =
                new HashMap<>();

        Map<String, Double> revenueByCity =
                new HashMap<>();


        // ------------------------------------------------
        // Process Requests
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            // Only successful payments
            if (!isSuccessfulPayment(request)) {
                continue;
            }

            if (request.getFinalPrice() == null) {
                continue;
            }

            Double amount =
                    request.getFinalPrice();

            if (amount < 0) {
                continue;
            }


            // --------------------------------------------
            // Revenue By Month
            // --------------------------------------------

            LocalDateTime date =
                    request.getCompletedAt();

            if (date != null) {

                String month =
                        date.format(
                                DateTimeFormatter.ofPattern(
                                        "yyyy-MM"
                                )
                        );

                revenueByMonth.put(
                        month,
                        revenueByMonth.getOrDefault(
                                month,
                                0.0
                        ) + amount
                );

            }


            // --------------------------------------------
            // Revenue By Service
            // --------------------------------------------

            String serviceName =
                    request.getServiceName();

            if (serviceName != null &&
                    !serviceName.isBlank()) {

                serviceName =
                        serviceName.trim();

                revenueByService.put(
                        serviceName,
                        revenueByService.getOrDefault(
                                serviceName,
                                0.0
                        ) + amount
                );

            }


            // --------------------------------------------
            // Revenue By City
            // --------------------------------------------


            User user = userService.findByUsername(request.getUserName());

            String city =
                    user.getCity();

            if (city != null &&
                    !city.isBlank()) {

                city =
                        city.trim();

                revenueByCity.put(
                        city,
                        revenueByCity.getOrDefault(
                                city,
                                0.0
                        ) + amount
                );

            }

        }


        // ------------------------------------------------
        // Round Values
        // ------------------------------------------------

        response.setRevenueByMonth(
                roundMap(revenueByMonth)
        );

        response.setRevenueByService(
                roundMap(revenueByService)
        );

        response.setRevenueByCity(
                roundMap(revenueByCity)
        );

        return response;

    }


    // ----------------------------------------------------
    // Successful Payment
    // ----------------------------------------------------

    private boolean isSuccessfulPayment(
            ServiceRequest request
    ) {

        if (request.getPaymentStatus() == null) {
            return false;
        }

        String status =
                request.getPaymentStatus()
                        .trim()
                        .toUpperCase();

        return status.equals("SUCCESS") ||
                status.equals("SUCCESSFUL") ||
                status.equals("PAID");

    }


    // ----------------------------------------------------
    // Round Map
    // ----------------------------------------------------

    private Map<String, Double> roundMap(
            Map<String, Double> values
    ) {

        Map<String, Double> result =
                new LinkedHashMap<>();

        for (Map.Entry<String, Double> entry :
                values.entrySet()) {

            result.put(
                    entry.getKey(),
                    round(entry.getValue())
            );

        }

        return result;

    }


    // ----------------------------------------------------
    // Round
    // ----------------------------------------------------

    private Double round(
            Double value
    ) {

        return MathUtils.round2(
                value
        );

    }

}
