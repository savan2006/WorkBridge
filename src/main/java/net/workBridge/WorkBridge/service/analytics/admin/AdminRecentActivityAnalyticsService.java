package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminRecentActivityResponse;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRecentRequestResponse;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRecentRatingResponse;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRecentUserResponse;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRecentWorkerResponse;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
public class AdminRecentActivityAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private UserRepository userRepository;


    // ----------------------------------------------------
    // Main Dashboard Method
    // ----------------------------------------------------

    public AdminRecentActivityResponse getRecentActivity() {

        AdminRecentActivityResponse response =
                new AdminRecentActivityResponse();

        response.setLatestRequests(
                getLatestRequests()
        );

        response.setLatestRatings(
                getLatestRatings()
        );

        response.setLatestWorkers(
                getLatestWorkers()
        );

        response.setLatestUsers(
                getLatestUsers()
        );

        /*
         * Latest payments will be added here
         * after using the actual Payment entity.
         */

        return response;

    }


    // ----------------------------------------------------
    // Latest Requests
    // ----------------------------------------------------

    private List<AdminRecentRequestResponse>
    getLatestRequests() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        requests.sort(

                Comparator.comparing(
                        ServiceRequest::getCreatedAt,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )

        );

        List<AdminRecentRequestResponse> response =
                new ArrayList<>();

        for (ServiceRequest request :
                requests.stream().limit(5).toList()) {

            AdminRecentRequestResponse dto =
                    new AdminRecentRequestResponse();

            if (request.getId() != null) {

                dto.setRequestId(
                        request.getId().toHexString()
                );

            }

            dto.setUserName(
                    request.getUserName()
            );

            dto.setServiceName(
                    request.getServiceName()
            );

            if (request.getStatus() != null) {

                dto.setStatus(
                        request.getStatus().name()
                );

            }

            dto.setCreatedAt(
                    request.getCreatedAt()
            );

            response.add(dto);

        }

        return response;

    }


    // ----------------------------------------------------
    // Latest Ratings
    // ----------------------------------------------------

    private List<AdminRecentRatingResponse>
    getLatestRatings() {

        List<Rating> ratings =
                ratingRepository.findAll();

        ratings.sort(

                Comparator.comparing(
                        Rating::getCreatedAt,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )

        );

        List<AdminRecentRatingResponse> response =
                new ArrayList<>();

        for (Rating rating :
                ratings.stream().limit(5).toList()) {

            AdminRecentRatingResponse dto =
                    new AdminRecentRatingResponse();

            if (rating.getId() != null) {

                dto.setRatingId(
                        rating.getId().toHexString()
                );

            }

            dto.setRating(
                    rating.getRating()
            );

            dto.setReview(
                    rating.getReview()
            );

            dto.setCreatedAt(
                    rating.getCreatedAt()
            );

            /*
             * Set workerId/userName according to
             * your Rating entity fields.
             */

            response.add(dto);

        }

        return response;

    }


    // ----------------------------------------------------
    // Latest Workers
    // ----------------------------------------------------

    private List<AdminRecentWorkerResponse>
    getLatestWorkers() {

        List<Worker> workers =
                workerRepository.findAll();

        workers.sort(

                Comparator.comparing(
                        Worker::getCreatedAt,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )

        );

        List<AdminRecentWorkerResponse> response =
                new ArrayList<>();

        for (Worker worker :
                workers.stream().limit(5).toList()) {

            AdminRecentWorkerResponse dto =
                    new AdminRecentWorkerResponse();

            if (worker.getId() != null) {

                dto.setWorkerId(
                        worker.getId().toHexString()
                );

            }

            dto.setUserName(
                    worker.getUserName()
            );

            dto.setProfession(
                    worker.getProfession()
            );

            dto.setVerified(
                    worker.isVerified()
            );

            dto.setAvailable(
                    worker.isAvailable()
            );

            dto.setCreatedAt(
                    worker.getCreatedAt()
            );

            response.add(dto);

        }

        return response;

    }


    // ----------------------------------------------------
    // Latest Users
    // ----------------------------------------------------

    private List<AdminRecentUserResponse>
    getLatestUsers() {

        List<User> users =
                userRepository.findAll();

        users.sort(

                Comparator.comparing(
                        User::getCreatedAt,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )

        );

        List<AdminRecentUserResponse> response =
                new ArrayList<>();

        for (User user :
                users.stream().limit(5).toList()) {

            AdminRecentUserResponse dto =
                    new AdminRecentUserResponse();

            if (user.getId() != null) {

                dto.setUserId(
                        user.getId().toHexString()
                );

            }

            dto.setUserName(
                    user.getUserName()
            );

            dto.setEmail(
                    user.getEmail()
            );

            dto.setCreatedAt(
                    user.getCreatedAt()
            );

            response.add(dto);

        }

        return response;

    }

}
