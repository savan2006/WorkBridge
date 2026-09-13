package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminRatingGrowthResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AdminRatingGrowthAnalyticsService {

    @Autowired
    private RatingRepository ratingRepository;


    // ----------------------------------------------------
    // Rating Growth Analytics
    // ----------------------------------------------------

    public AdminRatingGrowthResponse getRatingGrowthAnalytics() {

        AdminRatingGrowthResponse response =
                new AdminRatingGrowthResponse();

        List<Rating> ratings =
                ratingRepository.findAll();


        long totalReviews = 0;

        double totalRating = 0.0;

        long ratingGrowth = 0;


        LocalDate today =
                LocalDate.now();

        LocalDate startOfMonth =
                today.withDayOfMonth(1);


        // ------------------------------------------------
        // Process Ratings
        // ------------------------------------------------

        for (Rating rating : ratings) {

            // --------------------------------------------
            // Ignore invalid ratings
            // --------------------------------------------

            if (rating.getRating() == null) {
                continue;
            }

            Integer value =
                    rating.getRating();

            if (value < 1 ||
                    value > 5) {

                continue;
            }


            // --------------------------------------------
            // Total Reviews
            // --------------------------------------------

            totalReviews++;

            totalRating += value;


            // --------------------------------------------
            // Rating Growth
            // --------------------------------------------

            if (rating.getCreatedAt() == null) {
                continue;
            }

            LocalDate ratingDate =
                    rating.getCreatedAt()
                            .toLocalDate();

            if (!ratingDate.isBefore(startOfMonth) &&
                    !ratingDate.isAfter(today)) {

                ratingGrowth++;

            }

        }


        // ------------------------------------------------
        // Average Rating
        // ------------------------------------------------

        double averageRating = 0.0;

        if (totalReviews > 0) {

            averageRating =
                    totalRating / totalReviews;

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setTotalReviews(
                totalReviews
        );

        response.setAverageRating(
                round(averageRating)
        );

        response.setRatingGrowth(
                ratingGrowth
        );

        return response;

    }


    // ----------------------------------------------------
    // Round
    // ----------------------------------------------------

    private Double round(
            Double value
    ) {

        return MathUtils.round2(
                value
        );

    }

}
