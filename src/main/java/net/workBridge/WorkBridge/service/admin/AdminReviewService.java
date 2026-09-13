package net.workBridge.WorkBridge.service.admin;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.admin.AdminReviewResponse;
import net.workBridge.WorkBridge.mapper.admin.AdminReviewMapper;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.service.rating.RatingService;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.exception.common.ResourceNotFoundException;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AdminReviewService {

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private AdminReviewMapper adminReviewMapper;

    @Autowired
    private RatingService ratingService;


    // ====================================================
    // GET ALL REVIEWS
    // ====================================================

    public List<AdminReviewResponse> getAllReviews() {

        List<Rating> ratings =
                ratingRepository.findAllByOrderByCreatedAtDesc();

        List<AdminReviewResponse> response =
                new ArrayList<>();

        for (Rating rating : ratings) {

            response.add(
                    adminReviewMapper.convertToResponse(rating)
            );
        }

        return response;
    }


    // ====================================================
    // GET REVIEW BY ID
    // ====================================================

    public AdminReviewResponse getReviewById(
            String reviewId
    ) {

        ObjectId id =
                convertObjectId(reviewId);

        Rating rating =
                ratingRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Review not found"
                                )
                        );

        return adminReviewMapper.convertToResponse(rating);
    }


    // ====================================================
// DELETE REVIEW
// ====================================================

    public boolean deleteReview(
            String reviewId
    ) {

        if (reviewId == null ||
                !ObjectId.isValid(reviewId)) {

            return false;
        }


        Rating rating =
                ratingRepository
                        .findById(
                                new ObjectId(reviewId)
                        )
                        .orElse(null);


        if (rating == null) {

            return false;
        }


        ratingRepository.delete(
                rating
        );


        Worker ratedWorker =
                workerRepository
                        .findById(
                                rating.getWorkerId()
                        )
                        .orElse(null);

        if (ratedWorker != null) {

            /*
             * Without this, the worker's averageRating/totalReviews
             * would permanently reflect a review that no longer
             * exists — this was the actual bug found while adding
             * logging here, not something introduced by it.
             */
            ratingService.recalculateWorkerRatingStats(
                    ratedWorker
            );
        }


        auditLogService.log(
                "ADMIN_DELETE_REVIEW",
                "RATING",
                reviewId,
                "Review permanently deleted by administrator."
        );


        log.warn(
                "Review permanently deleted by admin: reviewId={}, workerId={}",
                reviewId,
                rating.getWorkerId()
        );


        return true;
    }


    // ====================================================
    // WORKER REVIEWS
    // ====================================================

    public List<AdminReviewResponse> workerReviews(
            String workerId
    ) {

        ObjectId id =
                convertObjectId(workerId);

        workerRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Worker not found"
                        )
                );

        List<Rating> ratings =
                ratingRepository.findByWorkerId(id);

        List<AdminReviewResponse> response =
                new ArrayList<>();

        for (Rating rating : ratings) {

            response.add(
                    adminReviewMapper.convertToResponse(rating)
            );
        }

        return response;
    }


    // ====================================================
    // AVERAGE RATING
    // ====================================================

    public Double averageRating(
            String workerId
    ) {

        ObjectId id =
                convertObjectId(workerId);

        workerRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Worker not found"
                        )
                );

        List<Rating> ratings =
                ratingRepository.findByWorkerId(id);

        if (ratings.isEmpty()) {
            return 0.0;
        }

        double total = 0.0;

        int count = 0;

        for (Rating rating : ratings) {

            if (rating.getRating() != null) {

                total += rating.getRating();

                count++;
            }
        }

        if (count == 0) {
            return 0.0;
        }

        return net.workBridge.WorkBridge.util.MathUtils.round2(
                total / count
        );
    }


    // ====================================================
    // CONVERT
    // ====================================================

    // ====================================================
    // OBJECT ID
    // ====================================================

    private ObjectId convertObjectId(
            String value
    ) {

        if (value == null ||
                value.isBlank()) {

            throw new IllegalArgumentException(
                    "Review ID is required"
            );
        }

        try {

            return new ObjectId(value);

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid review ID"
            );
        }
    }
}
