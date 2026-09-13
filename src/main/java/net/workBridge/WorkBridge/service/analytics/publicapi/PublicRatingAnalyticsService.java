package net.workBridge.WorkBridge.service.analytics.publicapi;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.publicapi.RatingAnalyticsResponse;
import net.workBridge.WorkBridge.dto.analytics.publicapi.RatingDistributionResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.workBridge.WorkBridge.entity.worker.Worker;

@Service
public class PublicRatingAnalyticsService {

    @Autowired
    private RatingRepository ratingRepository;

    // ----------------------------------------------------
    // Average Worker Rating
    // ----------------------------------------------------

    public RatingAnalyticsResponse getAverageWorkerRating() {

        List<Rating> ratings =
                ratingRepository.findAll();

        double totalRating = 0;

        long totalRatings = 0;

        for (Rating rating : ratings) {

            if (rating.getRating() == null) {

                continue;

            }

            if (rating.getRating() < 1 ||
                    rating.getRating() > 5) {

                continue;

            }

            totalRating += rating.getRating();

            totalRatings++;

        }

        RatingAnalyticsResponse response =
                new RatingAnalyticsResponse();

        response.setTotalRatings(totalRatings);

        if (totalRatings == 0) {

            response.setAverageRating(0.0);

            return response;

        }

        double average =
                totalRating / totalRatings;

        response.setAverageRating(
                MathUtils.round2(
                average
        )
        );

        return response;

    }

    // ----------------------------------------------------
    // Rating Distribution
    // ----------------------------------------------------

    public List<RatingDistributionResponse> getRatingDistribution() {

        List<Rating> ratings =
                ratingRepository.findAll();

        Map<Integer, Long> ratingCount =
                new TreeMap<>();

        for (int rating = 1; rating <= 5; rating++) {

            ratingCount.put(
                    rating,
                    0L
            );

        }

        long totalRatings = 0;

        for (Rating rating : ratings) {

            if (rating.getRating() == null) {

                continue;

            }

            Integer ratingValue =
                    rating.getRating();

            if (ratingValue < 1 ||
                    ratingValue > 5) {

                continue;

            }

            ratingCount.put(

                    ratingValue,

                    ratingCount.get(ratingValue) + 1

            );

            totalRatings++;

        }

        List<RatingDistributionResponse> response =
                new ArrayList<>();

        for (Map.Entry<Integer, Long> entry :
                ratingCount.entrySet()) {

            RatingDistributionResponse dto =
                    new RatingDistributionResponse();

            dto.setRating(
                    entry.getKey()
            );

            dto.setTotalReviews(
                    entry.getValue()
            );

            if (totalRatings == 0) {

                dto.setPercentage(0.0);

            } else {

                double percentage =
                        (entry.getValue() * 100.0)
                                / totalRatings;

                dto.setPercentage(
                        MathUtils.round2(
                percentage
        )
                );

            }

            response.add(dto);

        }

        response.sort(

                (rating1, rating2) ->
                        Integer.compare(

                                rating2.getRating(),

                                rating1.getRating()

                        )

        );

        return response;

    }

}
