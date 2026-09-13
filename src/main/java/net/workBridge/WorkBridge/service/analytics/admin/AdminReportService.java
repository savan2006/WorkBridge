package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
public class AdminReportService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private RatingRepository ratingRepository;


    // ----------------------------------------------------
    // Revenue Report
    // ----------------------------------------------------

    public String generateRevenueReport() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "Request ID,Service,Worker Price,"
                        + "Platform Charge,Final Price,Payment Status,"
                        + "Created At\n"
        );

        double totalRevenue = 0;


        for (ServiceRequest request : requests) {

            Double finalPrice =
                    request.getFinalPrice();

            if (finalPrice == null) {

                finalPrice = 0.0;

            }

            totalRevenue += finalPrice;


            csv.append(
                            value(request.getId()))
                    .append(",")
                    .append(value(request.getServiceName()))
                    .append(",")
                    .append(value(request.getWorkerPrice()))
                    .append(",")
                    .append(value(request.getPlatformCharge()))
                    .append(",")
                    .append(value(request.getFinalPrice()))
                    .append(",")
                    .append(value(request.getPaymentStatus()))
                    .append(",")
                    .append(value(request.getCreatedAt()))
                    .append("\n");

        }


        csv.append("\n");
        csv.append("Total Revenue,")
                .append(totalRevenue)
                .append("\n");

        return csv.toString();

    }


    // ----------------------------------------------------
    // Worker Report
    // ----------------------------------------------------

    public String generateWorkerReport() {

        List<Worker> workers =
                workerRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "Worker ID,User Name,Profession,"
                        + "Experience,Average Rating,Total Reviews,"
                        + "Completed Jobs,Verified,Available,City,State\n"
        );


        for (Worker worker : workers) {

            csv.append(
                            value(worker.getId()))
                    .append(",")
                    .append(value(worker.getUserName()))
                    .append(",")
                    .append(value(worker.getProfession()))
                    .append(",")
                    .append(value(worker.getExperience()))
                    .append(",")
                    .append(value(worker.getAverageRating()))
                    .append(",")
                    .append(value(worker.getTotalReviews()))
                    .append(",")
                    .append(value(worker.getCompletedJobs()))
                    .append(",")
                    .append(value(worker.isVerified()))
                    .append(",")
                    .append(value(worker.isAvailable()))
                    .append(",")
                    .append(value(worker.getCity()))
                    .append(",")
                    .append(value(worker.getState()))
                    .append("\n");

        }

        return csv.toString();

    }


    // ----------------------------------------------------
    // User Report
    // ----------------------------------------------------

    public String generateUserReport() {

        List<User> users =
                userRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "User ID,User Name,Email,Gender,"
                        + "City,State,Country,Pincode,"
                        + "Latitude,Longitude,Created At\n"
        );


        for (User user : users) {

            csv.append(
                            value(user.getId()))
                    .append(",")
                    .append(value(user.getUserName()))
                    .append(",")
                    .append(value(user.getEmail()))
                    .append(",")
                    .append(value(user.getGender()))
                    .append(",")
                    .append(value(user.getCity()))
                    .append(",")
                    .append(value(user.getState()))
                    .append(",")
                    .append(value(user.getCountry()))
                    .append(",")
                    .append(value(user.getPincode()))
                    .append(",")
                    .append(value(user.getLatitude()))
                    .append(",")
                    .append(value(user.getLongitude()))
                    .append(",")
                    .append(value(user.getCreatedAt()))
                    .append("\n");

        }

        return csv.toString();

    }


    // ----------------------------------------------------
    // Request Report
    // ----------------------------------------------------

    public String generateRequestReport() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "Request ID,User,Service,Description,"
                        + "Worker,Status,Worker Price,"
                        + "Platform Charge,Final Price,"
                        + "Accepted At,Work Started At,"
                        + "Completed At,Created At\n"
        );


        for (ServiceRequest request : requests) {

            csv.append(
                            value(request.getId()))
                    .append(",")
                    .append(value(request.getUserName()))
                    .append(",")
                    .append(value(request.getServiceName()))
                    .append(",")
                    .append(value(request.getDescription()))
                    .append(",")
                    .append(value(request.getWorkerName()))
                    .append(",")
                    .append(value(request.getStatus()))
                    .append(",")
                    .append(value(request.getWorkerPrice()))
                    .append(",")
                    .append(value(request.getPlatformCharge()))
                    .append(",")
                    .append(value(request.getFinalPrice()))
                    .append(",")
                    .append(value(request.getAcceptedAt()))
                    .append(",")
                    .append(value(request.getWorkStartedAt()))
                    .append(",")
                    .append(value(request.getCompletedAt()))
                    .append(",")
                    .append(value(request.getCreatedAt()))
                    .append("\n");

        }

        return csv.toString();

    }


    // ----------------------------------------------------
    // Payment Report
    // ----------------------------------------------------

    public String generatePaymentReport() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "Request ID,User,Worker,Service,"
                        + "Order ID,Payment ID,Payment Status,"
                        + "Worker Price,Platform Charge,Final Price,"
                        + "Created At\n"
        );


        for (ServiceRequest request : requests) {

            /*
             * Only include requests that contain
             * payment information.
             */

            if (request.getPaymentId() == null &&
                    request.getOrderId() == null &&
                    request.getPaymentStatus() == null) {

                continue;

            }


            csv.append(
                            value(request.getId()))
                    .append(",")
                    .append(value(request.getUserName()))
                    .append(",")
                    .append(value(request.getWorkerName()))
                    .append(",")
                    .append(value(request.getServiceName()))
                    .append(",")
                    .append(value(request.getOrderId()))
                    .append(",")
                    .append(value(request.getPaymentId()))
                    .append(",")
                    .append(value(request.getPaymentStatus()))
                    .append(",")
                    .append(value(request.getWorkerPrice()))
                    .append(",")
                    .append(value(request.getPlatformCharge()))
                    .append(",")
                    .append(value(request.getFinalPrice()))
                    .append(",")
                    .append(value(request.getCreatedAt()))
                    .append("\n");

        }

        return csv.toString();

    }


    // ----------------------------------------------------
    // Rating Report
    // ----------------------------------------------------

    public String generateRatingReport() {

        List<Rating> ratings =
                ratingRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "Rating ID,Service Request ID,"
                        + "Worker ID,User,Rating,Review,Created At\n"
        );


        for (Rating rating : ratings) {

            csv.append(
                            value(rating.getId()))
                    .append(",")
                    .append(value(rating.getServiceRequestId()))
                    .append(",")
                    .append(value(rating.getWorkerId()))
                    .append(",")
                    .append(value(rating.getUserName()))
                    .append(",")
                    .append(value(rating.getRating()))
                    .append(",")
                    .append(value(rating.getReview()))
                    .append(",")
                    .append(value(rating.getCreatedAt()))
                    .append("\n");

        }

        return csv.toString();

    }


    // ----------------------------------------------------
    // Service Report
    // ----------------------------------------------------

    public String generateServiceReport() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        StringBuilder csv =
                new StringBuilder();

        csv.append(
                "Service,Total Requests,Completed,"
                        + "Cancelled,Pending,Average Price\n"
        );


        /*
         * Service statistics are calculated from
         * ServiceRequest.serviceName.
         */

        java.util.Map<String, Integer>
                totalRequests =
                new java.util.HashMap<>();

        java.util.Map<String, Integer>
                completedRequests =
                new java.util.HashMap<>();

        java.util.Map<String, Integer>
                cancelledRequests =
                new java.util.HashMap<>();

        java.util.Map<String, Integer>
                pendingRequests =
                new java.util.HashMap<>();

        java.util.Map<String, Double>
                totalPrices =
                new java.util.HashMap<>();


        for (ServiceRequest request : requests) {

            if (request.getServiceName() == null ||
                    request.getServiceName()
                            .trim()
                            .isEmpty()) {

                continue;

            }


            String service =
                    request.getServiceName()
                            .trim();


            totalRequests.put(
                    service,
                    totalRequests.getOrDefault(
                            service,
                            0
                    ) + 1
            );


            if (request.getStatus() != null) {

                String status =
                        request.getStatus()
                                .name();


                if (status.equalsIgnoreCase("COMPLETED")) {

                    completedRequests.put(
                            service,
                            completedRequests.getOrDefault(
                                    service,
                                    0
                            ) + 1
                    );

                }


                if (status.equalsIgnoreCase("CANCELLED")) {

                    cancelledRequests.put(
                            service,
                            cancelledRequests.getOrDefault(
                                    service,
                                    0
                            ) + 1
                    );

                }


                if (status.equalsIgnoreCase("PENDING")) {

                    pendingRequests.put(
                            service,
                            pendingRequests.getOrDefault(
                                    service,
                                    0
                            ) + 1
                    );

                }

            }


            if (request.getFinalPrice() != null) {

                totalPrices.put(
                        service,
                        totalPrices.getOrDefault(
                                service,
                                0.0
                        ) + request.getFinalPrice()
                );

            }

        }


        for (String service :
                totalRequests.keySet()) {

            int total =
                    totalRequests.get(service);

            int completed =
                    completedRequests.getOrDefault(
                            service,
                            0
                    );

            int cancelled =
                    cancelledRequests.getOrDefault(
                            service,
                            0
                    );

            int pending =
                    pendingRequests.getOrDefault(
                            service,
                            0
                    );

            double price =
                    totalPrices.getOrDefault(
                            service,
                            0.0
                    );


            double averagePrice;

            if (total == 0) {

                averagePrice = 0;

            } else {

                averagePrice =
                        price / total;

            }


            csv.append(
                            escape(service))
                    .append(",")
                    .append(total)
                    .append(",")
                    .append(completed)
                    .append(",")
                    .append(cancelled)
                    .append(",")
                    .append(pending)
                    .append(",")
                    .append(
                            MathUtils.round2(
                averagePrice
        )
                    )
                    .append("\n");

        }


        return csv.toString();

    }


    // ----------------------------------------------------
    // CSV Value
    // ----------------------------------------------------

    private String value(Object value) {

        if (value == null) {

            return "";

        }

        return escape(
                String.valueOf(value)
        );

    }


    // ----------------------------------------------------
    // CSV Escape
    // ----------------------------------------------------

    private String escape(String value) {

        if (value == null) {

            return "";

        }


        value =
                value.replace(
                        "\"",
                        "\"\""
                );


        if (value.contains(",") ||
                value.contains("\"") ||
                value.contains("\n")) {

            return "\"" + value + "\"";

        }


        return value;

    }

}
