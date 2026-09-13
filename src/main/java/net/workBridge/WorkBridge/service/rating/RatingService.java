package net.workBridge.WorkBridge.service.rating;

import net.workBridge.WorkBridge.entity.rating.Rating;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class RatingService {

    @Autowired
    private RatingRepository ratingRepository;


    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    @Autowired
    private WorkerRepository workerRepository;


    @Autowired
    private MongoTemplate mongoTemplate;


    // ====================================================
    // SUBMIT RATING
    // ====================================================

    @Transactional
    public String submitRating(
            String requestId,
            Integer rating,
            String review,
            String userName,
            Model model
    ) {

        // ------------------------------------------------
        // Validate request ID
        // ------------------------------------------------

        if (requestId == null ||
                requestId.isBlank()) {

            model.addAttribute(
                    "message",
                    "Request ID is required."
            );

            return "error";
        }


        ObjectId objectId;

        try {

            objectId =
                    new ObjectId(
                            requestId.trim()
                    );

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "message",
                    "Invalid request ID."
            );

            return "error";
        }


        // ------------------------------------------------
        // Validate authenticated user
        // ------------------------------------------------

        if (userName == null ||
                userName.isBlank()) {

            model.addAttribute(
                    "message",
                    "Authentication is required."
            );

            return "error";
        }


        String cleanUserName =
                userName.trim();


        // ------------------------------------------------
        // Validate rating
        // ------------------------------------------------

        if (rating == null ||
                rating < 1 ||
                rating > 5) {

            model.addAttribute(
                    "message",
                    "Rating must be between 1 and 5."
            );

            return "error";
        }


        // ------------------------------------------------
        // Validate review
        // ------------------------------------------------

        if (review == null ||
                review.trim().isEmpty()) {

            model.addAttribute(
                    "message",
                    "Review is required."
            );

            return "error";
        }


        review =
                review.trim();


        if (review.length() > 1000) {

            model.addAttribute(
                    "message",
                    "Review cannot exceed 1000 characters."
            );

            return "error";
        }


        // ------------------------------------------------
        // Find service request
        // ------------------------------------------------

        ServiceRequest request =
                serviceRequestRepository
                        .findById(
                                objectId
                        )
                        .orElse(null);


        if (request == null) {

            model.addAttribute(
                    "message",
                    "Service request not found."
            );

            return "error";
        }


        // ------------------------------------------------
        // Ownership
        // ------------------------------------------------

        if (request.getUserName() == null ||
                !request.getUserName()
                        .equals(
                                cleanUserName
                        )) {

            model.addAttribute(
                    "message",
                    "You are not allowed to rate this request."
            );

            return "error";
        }


        // ------------------------------------------------
        // Request must be completed
        // ------------------------------------------------

        if (request.getStatus()
                != ServiceRequestStatus.COMPLETED) {

            model.addAttribute(
                    "message",
                    "You can rate a request only after it is completed."
            );

            return "error";
        }


        // ------------------------------------------------
        // Worker must exist
        // ------------------------------------------------

        if (request.getAcceptedWorkerId() == null) {

            model.addAttribute(
                    "message",
                    "Worker information is missing."
            );

            return "error";
        }


        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);


        if (worker == null) {

            model.addAttribute(
                    "message",
                    "Worker not found."
            );

            return "error";
        }


        // ------------------------------------------------
        // Fast duplicate check
        // ------------------------------------------------

        if (ratingRepository
                .existsByServiceRequestId(
                        request.getId()
                )) {

            model.addAttribute(
                    "message",
                    "This request has already been rated."
            );

            return "error";
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // CREATE RATING
        // =================================================

        Rating ratingEntity =
                new Rating();


        ratingEntity.setServiceRequestId(
                request.getId()
        );


        ratingEntity.setWorkerId(
                worker.getId()
        );


        ratingEntity.setUserName(
                cleanUserName
        );


        ratingEntity.setRating(
                rating
        );


        ratingEntity.setReview(
                review
        );


        ratingEntity.setCreatedAt(
                now
        );


        // =================================================
        // SAVE RATING
        // =================================================

        try {

            ratingRepository.save(
                    ratingEntity
            );

        } catch (DuplicateKeyException exception) {

            model.addAttribute(
                    "message",
                    "This request has already been rated."
            );

            return "error";
        }


        // =================================================
        // ATOMIC REQUEST CLOSE
        // =================================================

        Query closeQuery =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        request.getId()
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        cleanUserName
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .COMPLETED
                                                )
                                )
                );


        Update closeUpdate =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus.CLOSED
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest closedRequest =
                mongoTemplate.findAndModify(
                        closeQuery,
                        closeUpdate,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (closedRequest == null) {

            /*
             * The request changed after the initial read.
             *
             * Remove the newly-created rating so a rating does
             * not remain attached to a request that could not
             * complete the rating transition.
             */
            if (ratingEntity.getId() != null) {

                ratingRepository.deleteById(
                        ratingEntity.getId()
                );
            }


            model.addAttribute(
                    "message",
                    "This request was changed before the rating could be completed."
            );

            return "error";
        }


        // =================================================
        // RECALCULATE WORKER STATISTICS
        // =================================================

        recalculateWorkerRatingStats(
                worker
        );


        // =================================================
        // SUCCESS
        // =================================================

        log.info(
                "Rating submitted: requestId={}, workerUserName={}, rating={}",
                requestId,
                worker.getUserName(),
                rating
        );

        model.addAttribute(
                "message",
                "Thank you for your valuable feedback."
        );


        return "thankYou";
    }


    // ====================================================
    // RECALCULATE WORKER RATING STATISTICS
    // ====================================================

    /*
     * Recomputes totalReviews/averageRating from every rating that
     * currently exists for this worker, rather than incrementing or
     * decrementing a running total. Safer against drift, and it's
     * the only correct approach for a review being deleted (see
     * AdminReviewService.deleteReview) rather than added — there is
     * no "subtract one rating" shortcut that stays correct if ratings
     * are ever deleted, edited, or backfilled.
     */
    public void recalculateWorkerRatingStats(Worker worker) {

        List<Rating> workerRatings =
                ratingRepository.findByWorkerId(
                        worker.getId()
                );


        int totalReviews =
                workerRatings.size();


        double totalRating =
                0.0;


        for (Rating workerRating :
                workerRatings) {

            if (workerRating == null ||
                    workerRating.getRating() == null) {

                continue;
            }


            totalRating +=
                    workerRating.getRating();
        }


        double averageRating =
                totalReviews == 0
                        ? 0.0
                        : totalRating / totalReviews;


        averageRating =
                net.workBridge.WorkBridge.util.MathUtils.round2(
                        averageRating
                );


        worker.setTotalReviews(
                totalReviews
        );


        worker.setAverageRating(
                averageRating
        );


        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );
    }
}
