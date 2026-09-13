package net.workBridge.WorkBridge.service.analytics.publicapi;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.publicapi.CityServiceAvailabilityResponse;
import net.workBridge.WorkBridge.dto.analytics.publicapi.ServiceAnalyticsResponse;
import net.workBridge.WorkBridge.dto.analytics.publicapi.TopWorkerResponse;
import net.workBridge.WorkBridge.dto.analytics.publicapi.WorkerDiscoveryResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.service.location.FindDistance;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PublicWorkerAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FindDistance findDistance;

    @Autowired
    private RatingRepository ratingRepository;


    // ----------------------------------------------------
// Convert Worker -> TopWorkerResponse
// ----------------------------------------------------

    private List<TopWorkerResponse> convertToTopWorkerResponse(
            List<Worker> workers
    ) {

        List<TopWorkerResponse> response =
                new ArrayList<>();

        for (Worker worker : workers) {

            TopWorkerResponse dto =
                    new TopWorkerResponse();

            dto.setWorkerId(
                    worker.getId().toHexString()
            );

            dto.setUserName(
                    worker.getUserName()
            );

            dto.setProfession(
                    worker.getProfession()
            );

            dto.setExperience(
                    worker.getExperience()
            );

            dto.setAverageRating(
                    worker.getAverageRating()
            );

            dto.setTotalReviews(
                    worker.getTotalReviews()
            );

            dto.setCompletedJobs(
                    worker.getCompletedJobs()
            );

            dto.setVerified(
                    worker.isVerified()
            );

            dto.setAvailable(
                    worker.isAvailable()
            );

            dto.setCity(
                    worker.getCity()
            );

            response.add(dto);

        }

        return response;

    }


    // ----------------------------------------------------
// Convert Worker -> WorkerDiscoveryResponse
// ----------------------------------------------------

    private WorkerDiscoveryResponse convertToDiscoveryResponse(

            Worker worker,

            Double distance

    ) {

        WorkerDiscoveryResponse dto =
                new WorkerDiscoveryResponse();

        dto.setWorkerId(
                worker.getId().toHexString()
        );

        dto.setUserName(
                worker.getUserName()
        );

        dto.setProfession(
                worker.getProfession()
        );

        dto.setExperience(
                worker.getExperience()
        );

        dto.setAverageRating(
                worker.getAverageRating()
        );

        dto.setCompletedJobs(
                worker.getCompletedJobs()
        );

        dto.setTotalReviews(
                worker.getTotalReviews()
        );

        dto.setVerified(
                worker.isVerified()
        );

        dto.setAvailable(
                worker.isAvailable()
        );

        dto.setCity(
                worker.getCity()
        );

        dto.setDistance(
                MathUtils.round2(
                distance
        )
        );

        return dto;

    }

// ----------------------------------------------------
// Get Logged-in User
// ----------------------------------------------------

    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {

            return null;
        }

        return userRepository.findByUserName(
                authentication.getName()
        );

    }


    // ----------------------------------------------------
// Sort By Distance & Return Top 10
// ----------------------------------------------------

    private List<WorkerDiscoveryResponse> sortAndLimit(

            List<WorkerDiscoveryResponse> workers

    ) {

        workers.sort(

                Comparator.comparing(
                        WorkerDiscoveryResponse::getDistance
                )

        );

        if (workers.size() > 10) {

            return workers.subList(0, 10);

        }

        return workers;

    }


    // ----------------------------------------------------
// Common Method for Nearby Workers
// ----------------------------------------------------

    private List<WorkerDiscoveryResponse> getNearbyWorkerList(

            boolean onlyAvailable

    ) {

        User user = getLoggedInUser();

        if (user == null ||
                user.getLatitude() == null ||
                user.getLongitude() == null) {

            return new ArrayList<>();

        }

        List<Worker> workers =
                workerRepository.findAll();

        List<WorkerDiscoveryResponse> response =
                new ArrayList<>();

        for (Worker worker : workers) {

            // Skip unavailable workers
            if (onlyAvailable &&
                    !worker.isAvailable()) {

                continue;

            }

            // Skip workers without location
            if (worker.getLatitude() == null ||
                    worker.getLongitude() == null) {

                continue;

            }

            Double distance =
                    findDistance.getDistance(

                            user.getLatitude(),
                            user.getLongitude(),

                            worker.getLatitude(),
                            worker.getLongitude()

                    );

            // Only workers within 20 KM
            if (distance > 20) {

                continue;

            }

            response.add(

                    convertToDiscoveryResponse(
                            worker,
                            distance
                    )

            );

        }

        return sortAndLimit(
                response
        );

    }

    // ----------------------------------------------------
// Top Rated Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getTopRatedWorkers() {

        List<Worker> workers =
                workerRepository
                        .findTop10ByOrderByAverageRatingDesc();

        return convertToTopWorkerResponse(workers);

    }


// ----------------------------------------------------
// Top Reviewed Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getTopReviewedWorkers() {

        List<Worker> workers =
                workerRepository
                        .findTop10ByOrderByTotalReviewsDesc();

        return convertToTopWorkerResponse(workers);

    }


// ----------------------------------------------------
// Most Completed Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getMostCompletedWorkers() {

        List<Worker> workers =
                workerRepository
                        .findTop10ByOrderByCompletedJobsDesc();

        return convertToTopWorkerResponse(workers);

    }


// ----------------------------------------------------
// Most Experienced Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getMostExperiencedWorkers() {

        List<Worker> workers =
                workerRepository
                        .findTop10ByOrderByExperienceDesc();

        return convertToTopWorkerResponse(workers);

    }


// ----------------------------------------------------
// Verified and Available Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getVerifiedWorkers() {

        List<Worker> workers =
                workerRepository
                        .findTop10ByVerifiedTrueAndAvailableTrueOrderByAverageRatingDesc();

        return convertToTopWorkerResponse(workers);

    }


// ----------------------------------------------------
// Recently Joined Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getRecentlyJoinedWorkers() {

        List<Worker> workers =
                workerRepository
                        .findTop10ByOrderByCreatedAtDesc();

        return convertToTopWorkerResponse(workers);

    }


// ----------------------------------------------------
// Workers Near Logged-in User
// ----------------------------------------------------

    public List<WorkerDiscoveryResponse> getNearbyWorkers() {

        return getNearbyWorkerList(false);

    }


// ----------------------------------------------------
// Available Workers Near Logged-in User
// ----------------------------------------------------

    public List<WorkerDiscoveryResponse> getAvailableNearbyWorkers() {

        return getNearbyWorkerList(true);

    }


    // ----------------------------------------------------
// Top Workers By Profession
// ----------------------------------------------------

    public List<TopWorkerResponse> getTopWorkersByProfession(
            String profession
    ) {

        if (profession == null ||
                profession.isBlank()) {

            return new ArrayList<>();

        }

        List<Worker> workers =
                workerRepository.findByProfessionIgnoreCase(
                        profession.trim()
                );

        workers.sort(

                (w1, w2) -> Double.compare(

                        calculateWorkerScore(w2),

                        calculateWorkerScore(w1)

                )

        );

        if (workers.size() > 10) {

            workers = workers.subList(0, 10);

        }

        return convertToTopWorkerResponse(
                workers
        );

    }

    // ----------------------------------------------------
// Service Availability By City
// ----------------------------------------------------

    public List<CityServiceAvailabilityResponse> getServiceAvailabilityByCity() {

        List<Worker> workers =
                workerRepository.findAll();

        Map<String, CityServiceAvailabilityResponse> cityMap =
                new HashMap<>();

        for (Worker worker : workers) {

            if (worker.getCity() == null ||
                    worker.getProfession() == null) {

                continue;

            }

            String city =
                    worker.getCity().trim();

            CityServiceAvailabilityResponse response =
                    cityMap.get(city);

            if (response == null) {

                response =
                        new CityServiceAvailabilityResponse();

                response.setCity(city);

                response.setTotalWorkers(0);

                response.setAvailableServices(
                        new ArrayList<>()
                );

                cityMap.put(
                        city,
                        response
                );

            }

            response.setTotalWorkers(
                    response.getTotalWorkers() + 1
            );

            if (!response.getAvailableServices().contains(
                    worker.getProfession()
            )) {

                response.getAvailableServices().add(
                        worker.getProfession()
                );

            }

        }

        List<CityServiceAvailabilityResponse> result =
                new ArrayList<>(cityMap.values());

        result.sort(

                Comparator.comparing(
                        CityServiceAvailabilityResponse::getCity
                )

        );

        return result;

    }


    // ----------------------------------------------------
// Calculate Worker Score
// ----------------------------------------------------

    private Double calculateWorkerScore(
            Worker worker
    ) {

        double score = 0;

        if (worker.getAverageRating() != null) {

            score += worker.getAverageRating() * 50;

        }

        if (worker.getCompletedJobs() != null) {

            score += worker.getCompletedJobs() * 2;

        }

        if (worker.getTotalReviews() != null) {

            score += worker.getTotalReviews();

        }

        if (worker.isVerified()) {

            score += 20;

        }

        if (worker.isAvailable()) {

            score += 10;

        }

        return score;

    }


    // ----------------------------------------------------
// Top Workers Near User
// ----------------------------------------------------

    public List<WorkerDiscoveryResponse> getTopWorkersNearUser() {

        User user = getLoggedInUser();

        if (user == null ||
                user.getLatitude() == null ||
                user.getLongitude() == null) {

            return new ArrayList<>();

        }

        List<Worker> workers =
                workerRepository.findAll();

        List<Worker> nearbyWorkers =
                new ArrayList<>();

        for (Worker worker : workers) {

            if (worker.getLatitude() == null ||
                    worker.getLongitude() == null) {

                continue;

            }

            Double distance =
                    findDistance.getDistance(

                            user.getLatitude(),
                            user.getLongitude(),

                            worker.getLatitude(),
                            worker.getLongitude()

                    );

            if (distance <= 20) {

                nearbyWorkers.add(worker);

            }

        }

        nearbyWorkers.sort(

                (w1, w2) -> Double.compare(

                        calculateWorkerScore(w2),

                        calculateWorkerScore(w1)

                )

        );

        List<WorkerDiscoveryResponse> response =
                new ArrayList<>();

        int limit =
                Math.min(10, nearbyWorkers.size());

        for (int i = 0; i < limit; i++) {

            Worker worker =
                    nearbyWorkers.get(i);

            Double distance =
                    findDistance.getDistance(

                            user.getLatitude(),
                            user.getLongitude(),

                            worker.getLatitude(),
                            worker.getLongitude()

                    );

            response.add(

                    convertToDiscoveryResponse(
                            worker,
                            distance
                    )

            );

        }

        return response;

    }

    // ----------------------------------------------------
// Nearby Available Workers
// ----------------------------------------------------

    public List<WorkerDiscoveryResponse> getNearbyAvailableWorkers() {

        return getNearbyWorkerList(true);

    }


    // ----------------------------------------------------
// Highest Rated Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getHighestRatedWorkers() {

        List<Worker> workers =
                workerRepository.findAll();

        workers.removeIf(worker ->

                worker.getAverageRating() == null ||

                        worker.getTotalReviews() == null ||

                        worker.getTotalReviews() == 0

        );

        workers.sort(

                Comparator.comparing(
                                Worker::getAverageRating
                        ).reversed()

                        .thenComparing(

                                Worker::getTotalReviews,

                                Comparator.reverseOrder()

                        )

        );

        if (workers.size() > 10) {

            workers =
                    workers.subList(0, 10);

        }

        return convertToTopWorkerResponse(
                workers
        );

    }


    // ----------------------------------------------------
// Recently Reviewed Workers
// ----------------------------------------------------

    public List<TopWorkerResponse> getRecentlyReviewedWorkers() {

        List<Rating> ratings =
                ratingRepository
                        .findTop10ByOrderByCreatedAtDesc();

        List<TopWorkerResponse> response =
                new ArrayList<>();

        Set<ObjectId> addedWorkers =
                new HashSet<>();

        for (Rating rating : ratings) {

            if (rating.getWorkerId() == null ||
                    addedWorkers.contains(
                            rating.getWorkerId()
                    )) {

                continue;

            }

            Worker worker =
                    workerRepository
                            .findById(
                                    rating.getWorkerId()
                            )
                            .orElse(null);

            if (worker == null) {

                continue;

            }

            response.addAll(

                    convertToTopWorkerResponse(
                            List.of(worker)
                    )

            );

            addedWorkers.add(
                    rating.getWorkerId()
            );

        }

        return response;

    }


    // ----------------------------------------------------
// Average Worker Rating
// ----------------------------------------------------

    public ServiceAnalyticsResponse getAverageWorkerRating() {

        List<Worker> workers =
                workerRepository.findAll();

        double totalRating = 0;

        int totalWorkers = 0;

        for (Worker worker : workers) {

            if (worker.getAverageRating() == null ||
                    worker.getTotalReviews() == null ||
                    worker.getTotalReviews() == 0) {

                continue;

            }

            totalRating +=
                    worker.getAverageRating();

            totalWorkers++;

        }

        ServiceAnalyticsResponse response =
                new ServiceAnalyticsResponse();

        if (totalWorkers == 0) {

            response.setAverageWorkerRating(
                    0.0
            );

            return response;

        }

        response.setAverageWorkerRating(

                MathUtils.round2(
                (totalRating / totalWorkers)
        )

        );

        return response;

    }


}
