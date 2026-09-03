package net.workBridge.WorkBridge.service.analytics.publicapi;

import net.workBridge.WorkBridge.dto.analytics.publicapi.ServiceAnalyticsResponse;
import net.workBridge.WorkBridge.dto.analytics.publicapi.ServiceTrendResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PublicServiceAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private UserRepository userRepository;


    // ----------------------------------------------------
    // Most Popular Services
    // ----------------------------------------------------

    public List<ServiceAnalyticsResponse> getMostPopularServices() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Long> serviceCount =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getServiceName() == null ||
                    request.getServiceName().isBlank()) {

                continue;

            }

            String serviceName =
                    request.getServiceName().trim();

            serviceCount.put(

                    serviceName,

                    serviceCount.getOrDefault(
                            serviceName,
                            0L
                    ) + 1

            );

        }

        List<ServiceAnalyticsResponse> response =
                new ArrayList<>();

        for (Map.Entry<String, Long> entry :
                serviceCount.entrySet()) {

            ServiceAnalyticsResponse dto =
                    new ServiceAnalyticsResponse();

            dto.setServiceName(
                    entry.getKey()
            );

            dto.setTotalRequests(
                    entry.getValue()
            );

            response.add(dto);

        }

        response.sort(

                Comparator.comparing(
                        ServiceAnalyticsResponse::getTotalRequests
                ).reversed()

        );

        if (response.size() > 10) {

            return response.subList(
                    0,
                    10
            );

        }

        return response;

    }

    // ----------------------------------------------------
// Trending Services (Last 30 Days)
// ----------------------------------------------------

    public List<ServiceTrendResponse> getTrendingServices() {

        LocalDateTime last30Days =
                LocalDateTime.now().minusDays(30);

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Long> serviceCount =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getCreatedAt() == null) {

                continue;

            }

            if (request.getCreatedAt().isBefore(last30Days)) {

                continue;

            }

            if (request.getServiceName() == null ||
                    request.getServiceName().isBlank()) {

                continue;

            }

            String serviceName =
                    request.getServiceName().trim();

            serviceCount.put(

                    serviceName,

                    serviceCount.getOrDefault(
                            serviceName,
                            0L
                    ) + 1

            );

        }

        List<ServiceTrendResponse> response =
                new ArrayList<>();

        for (Map.Entry<String, Long> entry :
                serviceCount.entrySet()) {

            ServiceTrendResponse dto =
                    new ServiceTrendResponse();

            dto.setServiceName(
                    entry.getKey()
            );

            dto.setTotalRequests(
                    entry.getValue()
            );

            response.add(dto);

        }

        response.sort(

                Comparator.comparing(
                        ServiceTrendResponse::getTotalRequests
                ).reversed()

        );

        if (response.size() > 10) {

            return response.subList(0, 10);

        }

        return response;

    }


    // ----------------------------------------------------
// Top 10 Requested Services
// ----------------------------------------------------

    public List<ServiceAnalyticsResponse> getTopRequestedServices() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Long> serviceCount =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getServiceName() == null ||
                    request.getServiceName().isBlank()) {

                continue;

            }

            String serviceName =
                    request.getServiceName().trim();

            serviceCount.put(

                    serviceName,

                    serviceCount.getOrDefault(
                            serviceName,
                            0L
                    ) + 1

            );

        }

        List<ServiceAnalyticsResponse> response =
                new ArrayList<>();

        for (Map.Entry<String, Long> entry :
                serviceCount.entrySet()) {

            ServiceAnalyticsResponse dto =
                    new ServiceAnalyticsResponse();

            dto.setServiceName(
                    entry.getKey()
            );

            dto.setTotalRequests(
                    entry.getValue()
            );

            response.add(dto);

        }

        response.sort(

                Comparator.comparing(
                        ServiceAnalyticsResponse::getTotalRequests
                ).reversed()

        );

        if (response.size() > 10) {

            return response.subList(
                    0,
                    10
            );

        }

        return response;

    }

// ----------------------------------------------------
// Average Service Price
// ----------------------------------------------------

    public List<ServiceAnalyticsResponse> getAverageServicePrice() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Double> totalPrice =
                new HashMap<>();

        Map<String, Integer> totalCount =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getServiceName() == null ||
                    request.getFinalPrice() == null) {

                continue;

            }

            String serviceName =
                    request.getServiceName().trim();

            totalPrice.put(

                    serviceName,

                    totalPrice.getOrDefault(
                            serviceName,
                            0.0
                    ) + request.getFinalPrice()

            );

            totalCount.put(

                    serviceName,

                    totalCount.getOrDefault(
                            serviceName,
                            0
                    ) + 1

            );

        }

        List<ServiceAnalyticsResponse> response =
                new ArrayList<>();

        for (String serviceName : totalPrice.keySet()) {

            ServiceAnalyticsResponse dto =
                    new ServiceAnalyticsResponse();

            dto.setServiceName(
                    serviceName
            );

            dto.setAveragePrice(

                    Math.round(

                            (totalPrice.get(serviceName)
                                    / totalCount.get(serviceName))

                                    * 100.0

                    ) / 100.0

            );

            response.add(dto);

        }

        response.sort(

                Comparator.comparing(
                        ServiceAnalyticsResponse::getAveragePrice
                ).reversed()

        );

        return response;

    }


    // ----------------------------------------------------
// Average Completion Time Per Service
// ----------------------------------------------------

    public List<ServiceAnalyticsResponse> getAverageCompletionTimePerService() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Double> totalHours =
                new HashMap<>();

        Map<String, Integer> totalCompleted =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getServiceName() == null ||
                    request.getCreatedAt() == null ||
                    request.getCompletedAt() == null) {

                continue;

            }

            long hours =
                    Duration.between(

                            request.getCreatedAt(),

                            request.getCompletedAt()

                    ).toHours();

            String serviceName =
                    request.getServiceName().trim();

            totalHours.put(

                    serviceName,

                    totalHours.getOrDefault(
                            serviceName,
                            0.0
                    ) + hours

            );

            totalCompleted.put(

                    serviceName,

                    totalCompleted.getOrDefault(
                            serviceName,
                            0
                    ) + 1

            );

        }

        List<ServiceAnalyticsResponse> response =
                new ArrayList<>();

        for (String serviceName : totalHours.keySet()) {

            ServiceAnalyticsResponse dto =
                    new ServiceAnalyticsResponse();

            dto.setServiceName(
                    serviceName
            );

            dto.setAverageCompletionHours(

                    Math.round(

                            (totalHours.get(serviceName)
                                    / totalCompleted.get(serviceName))

                                    * 100.0

                    ) / 100.0

            );

            response.add(dto);

        }

        response.sort(

                Comparator.comparing(
                        ServiceAnalyticsResponse::getAverageCompletionHours
                )

        );

        return response;

    }


    // ----------------------------------------------------
// Popular Services In User's City
// ----------------------------------------------------

    public List<ServiceAnalyticsResponse> getPopularServicesInUserCity() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String userName =
                authentication.getName();

        User user =
                userRepository.findByUserName(
                        userName
                );

        if (user == null ||
                user.getCity() == null) {

            return new ArrayList<>();

        }

        String city =
                user.getCity().trim();

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        Map<String, Long> serviceCount =
                new HashMap<>();

        for (ServiceRequest request : requests) {

            if (request.getServiceName() == null ||
                    request.getUserName() == null) {

                continue;

            }

            User requestUser =
                    userRepository.findByUserName(
                            request.getUserName()
                    );

            if (requestUser == null ||
                    requestUser.getCity() == null) {

                continue;

            }

            if (!requestUser.getCity().equalsIgnoreCase(city)) {

                continue;

            }

            String serviceName =
                    request.getServiceName().trim();

            serviceCount.put(

                    serviceName,

                    serviceCount.getOrDefault(
                            serviceName,
                            0L
                    ) + 1

            );

        }

        List<ServiceAnalyticsResponse> response =
                new ArrayList<>();

        for (Map.Entry<String, Long> entry :
                serviceCount.entrySet()) {

            ServiceAnalyticsResponse dto =
                    new ServiceAnalyticsResponse();

            dto.setServiceName(
                    entry.getKey()
            );

            dto.setTotalRequests(
                    entry.getValue()
            );

            response.add(dto);

        }

        response.sort(

                Comparator.comparing(
                        ServiceAnalyticsResponse::getTotalRequests
                ).reversed()

        );

        if (response.size() > 10) {

            return response.subList(
                    0,
                    10
            );

        }

        return response;

    }


}
