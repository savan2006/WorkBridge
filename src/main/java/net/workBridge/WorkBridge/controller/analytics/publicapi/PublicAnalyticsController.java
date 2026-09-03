package net.workBridge.WorkBridge.controller.analytics.publicapi;

import net.workBridge.WorkBridge.dto.analytics.publicapi.*;
import net.workBridge.WorkBridge.service.analytics.publicapi.PublicRatingAnalyticsService;
import net.workBridge.WorkBridge.service.analytics.publicapi.PublicServiceAnalyticsService;
import net.workBridge.WorkBridge.service.analytics.publicapi.PublicWorkerAnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;

@RestController
@RequestMapping("/user")
public class PublicAnalyticsController {


    @Autowired
    private PublicWorkerAnalyticsService publicWorkerAnalyticsService;

    @Autowired
    private PublicServiceAnalyticsService publicServiceAnalyticsService;

    @Autowired
    private PublicRatingAnalyticsService publicRatingAnalyticsService;


    // ----------------------------------------------------
    // Worker Discovery Analytics
    // ----------------------------------------------------

    // Top Rated Workers
    @GetMapping("/analytics/workers/top-rated")
    public List<TopWorkerResponse> getTopRatedWorkers() {

        return publicWorkerAnalyticsService
                .getTopRatedWorkers();

    }

    // Top Reviewed Workers
    @GetMapping("/analytics/workers/top-reviewed")
    public List<TopWorkerResponse> getTopReviewedWorkers() {

        return publicWorkerAnalyticsService
                .getTopReviewedWorkers();

    }

    // Most Completed Workers
    @GetMapping("/analytics/workers/most-completed")
    public List<TopWorkerResponse> getMostCompletedWorkers() {

        return publicWorkerAnalyticsService
                .getMostCompletedWorkers();

    }

    // Most Experienced Workers
    @GetMapping("/analytics/workers/most-experienced")
    public List<TopWorkerResponse> getMostExperiencedWorkers() {

        return publicWorkerAnalyticsService
                .getMostExperiencedWorkers();

    }

    // Verified Workers
    @GetMapping("/analytics/workers/verified")
    public List<TopWorkerResponse> getVerifiedWorkers() {

        return publicWorkerAnalyticsService
                .getVerifiedWorkers();

    }

    // Recently Joined Workers
    @GetMapping("/analytics/workers/recently-joined")
    public List<TopWorkerResponse> getRecentlyJoinedWorkers() {

        return publicWorkerAnalyticsService
                .getRecentlyJoinedWorkers();

    }

    // Workers Near You
    @GetMapping("/analytics/workers/nearby")
    public List<WorkerDiscoveryResponse> getNearbyWorkers() {

        return publicWorkerAnalyticsService
                .getNearbyWorkers();

    }

    // Available Workers Near You
    @GetMapping("/analytics/workers/nearby/available")
    public List<WorkerDiscoveryResponse> getAvailableNearbyWorkers() {

        return publicWorkerAnalyticsService
                .getAvailableNearbyWorkers();

    }


// ----------------------------------------------------
// Top Workers By Profession
// ----------------------------------------------------

    @GetMapping("/analytics/workers/top-by-profession")
    public List<TopWorkerResponse> getTopWorkersByProfession(

            @RequestParam String profession

    ) {

        return publicWorkerAnalyticsService
                .getTopWorkersByProfession(
                        profession
                );

    }

// ----------------------------------------------------
// Most Popular Services
// ----------------------------------------------------

    @GetMapping("/analytics/services/most-popular")
    public List<ServiceAnalyticsResponse> getMostPopularServices() {

        return publicServiceAnalyticsService
                .getMostPopularServices();

    }

    // ----------------------------------------------------
// Trending Services
// ----------------------------------------------------

    @GetMapping("/analytics/services/trending")
    public List<ServiceTrendResponse> getTrendingServices() {

        return publicServiceAnalyticsService
                .getTrendingServices();

    }


// ----------------------------------------------------
// Top 10 Requested Services
// ----------------------------------------------------

    @GetMapping("/analytics/services/top-requested")
    public List<ServiceAnalyticsResponse> getTopRequestedServices() {

        return publicServiceAnalyticsService
                .getTopRequestedServices();

    }


    // ----------------------------------------------------
// Average Service Price
// ----------------------------------------------------

    @GetMapping("/analytics/services/average-price")
    public List<ServiceAnalyticsResponse> getAverageServicePrice() {

        return publicServiceAnalyticsService
                .getAverageServicePrice();

    }


    // ----------------------------------------------------
// Average Completion Time Per Service
// ----------------------------------------------------

    @GetMapping("/analytics/services/average-completion-time")
    public List<ServiceAnalyticsResponse> getAverageCompletionTimePerService() {

        return publicServiceAnalyticsService
                .getAverageCompletionTimePerService();

    }


    // ----------------------------------------------------
// Service Availability By City
// ----------------------------------------------------

    @GetMapping("/analytics/services/city-availability")
    public List<CityServiceAvailabilityResponse> getServiceAvailabilityByCity() {

        return publicWorkerAnalyticsService
                .getServiceAvailabilityByCity();

    }

    // ----------------------------------------------------
// Top Workers Near User
// ----------------------------------------------------

    @GetMapping("/analytics/location/top-workers-nearby")
    public List<WorkerDiscoveryResponse> getTopWorkersNearUser() {

        return publicWorkerAnalyticsService
                .getTopWorkersNearUser();

    }


    // ----------------------------------------------------
// Popular Services In User's City
// ----------------------------------------------------

    @GetMapping("/analytics/location/popular-services")
    public List<ServiceAnalyticsResponse> getPopularServicesInUserCity() {

        return publicServiceAnalyticsService
                .getPopularServicesInUserCity();

    }


    // ----------------------------------------------------
// Nearby Available Workers
// ----------------------------------------------------

    @GetMapping("/analytics/location/nearby-available-workers")
    public List<WorkerDiscoveryResponse> getNearbyAvailableWorkers() {

        return publicWorkerAnalyticsService
                .getNearbyAvailableWorkers();

    }


    // ----------------------------------------------------
// Highest Rated Workers
// ----------------------------------------------------

    @GetMapping("/analytics/ratings/highest-rated-workers")
    public List<TopWorkerResponse> getHighestRatedWorkers() {

        return publicWorkerAnalyticsService
                .getHighestRatedWorkers();

    }


    // ----------------------------------------------------
// Recently Reviewed Workers
// ----------------------------------------------------

    @GetMapping("/analytics/ratings/recently-reviewed-workers")
    public List<TopWorkerResponse> getRecentlyReviewedWorkers() {

        return publicWorkerAnalyticsService
                .getRecentlyReviewedWorkers();

    }


    // ----------------------------------------------------
// Average Worker Rating
// ----------------------------------------------------

    @GetMapping("/analytics/ratings/average-worker-rating")
    public RatingAnalyticsResponse getAverageWorkerRating() {

        return publicRatingAnalyticsService
                .getAverageWorkerRating();

    }


// ----------------------------------------------------
// Rating Distribution
// ----------------------------------------------------

    @GetMapping("/analytics/ratings/distribution")
    public List<RatingDistributionResponse> getRatingDistribution() {

        return publicRatingAnalyticsService
                .getRatingDistribution();

    }
}


