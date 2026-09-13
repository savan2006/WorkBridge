package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminServiceStatisticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminServiceAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Service Statistics
    // ----------------------------------------------------

    public AdminServiceStatisticsResponse getServiceStatistics() {

        AdminServiceStatisticsResponse response =
                new AdminServiceStatisticsResponse();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Long> serviceCounts =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            String serviceName =
                    request.getServiceName();

            if (serviceName == null ||
                    serviceName.isBlank()) {

                continue;

            }

            String service =
                    serviceName.trim();

            serviceCounts.put(

                    service,

                    serviceCounts.getOrDefault(
                            service,
                            0L
                    ) + 1

            );

        }

        response.setRequestsPerService(
                serviceCounts
        );

        response.setMostRequestedService(
                getMostRequestedService(
                        serviceCounts
                )
        );

        response.setLeastRequestedService(
                getLeastRequestedService(
                        serviceCounts
                )
        );

        response.setTop10Services(
                getTop10Services(
                        serviceCounts
                )
        );

        response.setServiceGrowth(
                getServiceGrowth(
                        requests
                )
        );

        return response;

    }


    // ----------------------------------------------------
    // Most Requested Service
    // ----------------------------------------------------

    private String getMostRequestedService(

            Map<String, Long> serviceCounts

    ) {

        if (serviceCounts.isEmpty()) {

            return null;

        }

        return serviceCounts
                .entrySet()
                .stream()
                .max(
                        Comparator.comparingLong(
                                Map.Entry::getValue
                        )
                )
                .map(
                        Map.Entry::getKey
                )
                .orElse(null);

    }


    // ----------------------------------------------------
    // Least Requested Service
    // ----------------------------------------------------

    private String getLeastRequestedService(

            Map<String, Long> serviceCounts

    ) {

        if (serviceCounts.isEmpty()) {

            return null;

        }

        return serviceCounts
                .entrySet()
                .stream()
                .min(
                        Comparator.comparingLong(
                                Map.Entry::getValue
                        )
                )
                .map(
                        Map.Entry::getKey
                )
                .orElse(null);

    }


    // ----------------------------------------------------
    // Top 10 Services
    // ----------------------------------------------------

    private List<String> getTop10Services(

            Map<String, Long> serviceCounts

    ) {

        return serviceCounts
                .entrySet()
                .stream()
                .sorted(

                        Map.Entry
                                .<String, Long>comparingByValue()
                                .reversed()

                )
                .limit(10)
                .map(
                        Map.Entry::getKey
                )
                .toList();

    }


    // ----------------------------------------------------
    // Service Growth
    // ----------------------------------------------------

    private Double getServiceGrowth(

            List<ServiceRequest> requests

    ) {

        LocalDate today =
                LocalDate.now();

        LocalDate firstDayOfCurrentMonth =
                today.withDayOfMonth(1);

        LocalDate firstDayOfPreviousMonth =
                firstDayOfCurrentMonth.minusMonths(1);

        long currentMonthRequests = 0;

        long previousMonthRequests = 0;

        for (ServiceRequest request : requests) {

            if (request.getCreatedAt() == null) {

                continue;

            }

            LocalDate requestDate =
                    request.getCreatedAt().toLocalDate();

            if (!requestDate.isBefore(
                    firstDayOfCurrentMonth
            )) {

                currentMonthRequests++;

            } else if (
                    !requestDate.isBefore(
                            firstDayOfPreviousMonth
                    )
            ) {

                previousMonthRequests++;

            }

        }

        // No previous data
        if (previousMonthRequests == 0) {

            if (currentMonthRequests == 0) {

                return 0.0;

            }

            return 100.0;

        }

        double growth =

                (
                        (currentMonthRequests -
                                previousMonthRequests)
                                * 100.0
                                /
                                previousMonthRequests
                );

        return MathUtils.round2(
                growth
        );

    }

}
