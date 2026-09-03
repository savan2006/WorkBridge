package net.workBridge.WorkBridge.service.analytics.worker;

import net.workBridge.WorkBridge.dto.analytics.worker.WorkerRatingAnalyticsResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class WorkerRatingAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private RatingRepository ratingRepository;

    public WorkerRatingAnalyticsResponse getRatingAnalytics(
            String userName
    ) {

        Worker worker =
                workerRepository.findByUserName(userName);

        WorkerRatingAnalyticsResponse response =
                new WorkerRatingAnalyticsResponse();

        if (worker == null) {

            response.setAverageRating(0.0);
            response.setTotalReviews(0);
            response.setLatestReviews(new ArrayList<>());
            response.setRatingTrend(0.0);

            return response;

        }

        List<Rating> ratings =
                ratingRepository.findByWorkerIdOrderByCreatedAtDesc(
                        worker.getId()
                );

        if (ratings.isEmpty()) {

            response.setAverageRating(0.0);
            response.setTotalReviews(0);
            response.setLatestReviews(new ArrayList<>());
            response.setRatingTrend(0.0);

            return response;

        }

        double total = 0;

        List<String> latestReviews =
                new ArrayList<>();

        int reviewCount = 0;

        for (Rating rating : ratings) {

            if (rating.getRating() != null) {

                total += rating.getRating();

            }

            if (rating.getReview() != null &&
                    !rating.getReview().isBlank() &&
                    reviewCount < 5) {

                latestReviews.add(
                        rating.getReview()
                );

                reviewCount++;

            }

        }

        response.setAverageRating(

                Math.round(

                        (total / ratings.size()) * 100.0

                ) / 100.0

        );

        response.setTotalReviews(
                ratings.size()
        );

        response.setLatestReviews(
                latestReviews
        );

        double trend = 0.0;

        if (ratings.size() >= 2) {

            trend =

                    ratings.get(0).getRating()

                            -

                            ratings.get(ratings.size() - 1).getRating();

        }

        response.setRatingTrend(

                Math.round(
                        trend * 100.0
                ) / 100.0

        );

        return response;

    }

}
