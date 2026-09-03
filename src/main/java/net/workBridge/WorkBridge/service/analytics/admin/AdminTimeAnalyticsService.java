package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminTimeAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminTimeAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Time Analytics
    // ----------------------------------------------------

    public AdminTimeAnalyticsResponse getTimeAnalytics() {

        AdminTimeAnalyticsResponse response =
                new AdminTimeAnalyticsResponse();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Long> monthlyDemand =
                new HashMap<>();

        Map<String, Long> dailyDemand =
                new HashMap<>();

        Map<String, Long> yearlyDemand =
                new HashMap<>();

        Map<Integer, Long> hourlyDemand =
                new HashMap<>();


        // ------------------------------------------------
        // Process Requests
        // ------------------------------------------------

        for (ServiceRequest request : requests) {

            if (request.getCreatedAt() == null) {

                continue;

            }

            LocalDateTime createdAt =
                    request.getCreatedAt();


            // --------------------------------------------
            // Monthly Demand
            // --------------------------------------------

            String month =
                    createdAt.format(
                            DateTimeFormatter.ofPattern(
                                    "yyyy-MM"
                            )
                    );

            monthlyDemand.put(

                    month,

                    monthlyDemand.getOrDefault(
                            month,
                            0L
                    ) + 1

            );


            // --------------------------------------------
            // Daily Demand
            // --------------------------------------------

            String day =
                    createdAt.toLocalDate().toString();

            dailyDemand.put(

                    day,

                    dailyDemand.getOrDefault(
                            day,
                            0L
                    ) + 1

            );


            // --------------------------------------------
            // Yearly Demand
            // --------------------------------------------

            String year =
                    String.valueOf(
                            createdAt.getYear()
                    );

            yearlyDemand.put(

                    year,

                    yearlyDemand.getOrDefault(
                            year,
                            0L
                    ) + 1

            );


            // --------------------------------------------
            // Peak Service Hours
            // --------------------------------------------

            int hour =
                    createdAt.getHour();

            hourlyDemand.put(

                    hour,

                    hourlyDemand.getOrDefault(
                            hour,
                            0L
                    ) + 1

            );

        }


        response.setMonthlyServiceDemand(
                monthlyDemand
        );

        response.setDailyDemand(
                dailyDemand
        );

        response.setYearlyDemand(
                yearlyDemand
        );


        // ------------------------------------------------
        // Find Peak Hour
        // ------------------------------------------------

        Integer peakHour = null;

        Long peakRequests = 0L;

        for (Map.Entry<Integer, Long> entry :
                hourlyDemand.entrySet()) {

            if (entry.getValue() > peakRequests) {

                peakHour =
                        entry.getKey();

                peakRequests =
                        entry.getValue();

            }

        }

        response.setPeakServiceHour(
                peakHour
        );

        response.setPeakServiceHourRequests(
                peakRequests
        );

        return response;

    }

}
