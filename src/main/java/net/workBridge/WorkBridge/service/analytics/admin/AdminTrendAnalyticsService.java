package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminTrendAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdminTrendAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Trend Analytics
    // ----------------------------------------------------

    public AdminTrendAnalyticsResponse
    getTrendAnalytics() {

        AdminTrendAnalyticsResponse response =
                new AdminTrendAnalyticsResponse();


        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        Map<Integer, Long> hourCounts =
                new HashMap<>();

        Map<String, Long> dayCounts =
                new HashMap<>();

        Map<Integer, Long> monthCounts =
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
            // Peak Usage Hours
            // --------------------------------------------

            int hour =
                    createdAt.getHour();

            hourCounts.put(
                    hour,
                    hourCounts.getOrDefault(
                            hour,
                            0L
                    ) + 1
            );


            // --------------------------------------------
            // Peak Booking Days
            // --------------------------------------------

            DayOfWeek day =
                    createdAt.getDayOfWeek();

            String dayName =
                    day.getDisplayName(
                            TextStyle.FULL,
                            Locale.ENGLISH
                    );

            dayCounts.put(
                    dayName,
                    dayCounts.getOrDefault(
                            dayName,
                            0L
                    ) + 1
            );


            // --------------------------------------------
            // Seasonal Trends
            // --------------------------------------------

            int month =
                    createdAt.getMonthValue();

            monthCounts.put(
                    month,
                    monthCounts.getOrDefault(
                            month,
                            0L
                    ) + 1
            );

        }


        // ------------------------------------------------
        // Peak Usage Hours
        // ------------------------------------------------

        response.setPeakUsageHours(
                sortDescending(hourCounts)
        );


        // ------------------------------------------------
        // Peak Booking Days
        // ------------------------------------------------

        response.setPeakBookingDays(
                sortDescending(dayCounts)
        );


        // ------------------------------------------------
        // Seasonal Trends
        // ------------------------------------------------

        response.setSeasonalTrends(
                createSeasonalTrends(monthCounts)
        );


        return response;

    }


    // ----------------------------------------------------
    // Sort Map By Count
    // ----------------------------------------------------

    private <K> Map<K, Long> sortDescending(
            Map<K, Long> map
    ) {

        List<Map.Entry<K, Long>> entries =
                new ArrayList<>(
                        map.entrySet()
                );


        entries.sort(
                Map.Entry
                        .<K, Long>comparingByValue()
                        .reversed()
        );


        Map<K, Long> result =
                new java.util.LinkedHashMap<>();


        for (Map.Entry<K, Long> entry :
                entries) {

            result.put(
                    entry.getKey(),
                    entry.getValue()
            );

        }


        return result;

    }


    // ----------------------------------------------------
    // Seasonal Trends
    // ----------------------------------------------------

    private List<AdminTrendAnalyticsResponse.SeasonalTrend>
    createSeasonalTrends(
            Map<Integer, Long> monthCounts
    ) {

        List<AdminTrendAnalyticsResponse.SeasonalTrend>
                response =
                new ArrayList<>();


        for (int month = 1;
             month <= 12;
             month++) {

            Month monthName =
                    Month.of(month);


            String name =
                    monthName.getDisplayName(
                            TextStyle.FULL,
                            Locale.ENGLISH
                    );


            Long count =
                    monthCounts.getOrDefault(
                            month,
                            0L
                    );


            response.add(

                    new AdminTrendAnalyticsResponse
                            .SeasonalTrend(
                            name,
                            count
                    )

            );

        }


        return response;

    }

}
