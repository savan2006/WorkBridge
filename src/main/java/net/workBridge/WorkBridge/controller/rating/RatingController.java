package net.workBridge.WorkBridge.controller.rating;

import net.workBridge.WorkBridge.dto.admin.AdminReviewResponse;
import net.workBridge.WorkBridge.service.admin.AdminReviewService;
import net.workBridge.WorkBridge.service.rating.RatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/rating")
public class RatingController {

    @Autowired
    private RatingService ratingService;

    @Autowired
    private AdminReviewService adminReviewService;


    // ====================================================
    // SUBMIT RATING
    // ====================================================

    @PostMapping("/submit")
    public String submitRating(
            @RequestParam String requestId,
            @RequestParam Integer rating,
            @RequestParam String review,
            Model model
    ) {

        String userName =
                getAuthenticatedUserName(model);

        if (userName == null) {
            return "error";
        }

        return ratingService.submitRating(
                requestId,
                rating,
                review,
                userName,
                model
        );
    }


    // ====================================================
    // ADMIN - ALL REVIEWS
    // ====================================================

    @GetMapping("/admin/all")
    public ResponseEntity<List<AdminReviewResponse>>
    getAllReviews() {

        return ResponseEntity.ok(
                adminReviewService.getAllReviews()
        );
    }


    // ====================================================
    // ADMIN - REVIEW BY ID
    // ====================================================

    @GetMapping("/admin/{reviewId}")
    public ResponseEntity<AdminReviewResponse>
    getReviewById(
            @PathVariable String reviewId
    ) {

        AdminReviewResponse review =
                adminReviewService.getReviewById(
                        reviewId
                );

        return ResponseEntity.ok(review);
    }


    // ====================================================
    // ADMIN - DELETE REVIEW
    // ====================================================

    @DeleteMapping("/admin/{reviewId}")
    public ResponseEntity<String>
    deleteReview(
            @PathVariable String reviewId
    ) {

        adminReviewService.deleteReview(
                reviewId
        );

        return ResponseEntity.ok(
                "Review deleted successfully."
        );
    }


    // ====================================================
    // ADMIN - WORKER REVIEWS
    // ====================================================

    @GetMapping("/admin/worker/{workerId}")
    public ResponseEntity<List<AdminReviewResponse>>
    workerReviews(
            @PathVariable String workerId
    ) {

        return ResponseEntity.ok(
                adminReviewService.workerReviews(
                        workerId
                )
        );
    }


    // ====================================================
    // ADMIN - WORKER AVERAGE
    // ====================================================

    @GetMapping("/admin/worker/{workerId}/average")
    public ResponseEntity<Double>
    averageRating(
            @PathVariable String workerId
    ) {

        return ResponseEntity.ok(
                adminReviewService.averageRating(
                        workerId
                )
        );
    }


    // ====================================================
    // AUTHENTICATED USERNAME
    // ====================================================

    /*
     * Returns null (with a model message set) instead of throwing —
     * this method backs an MVC (Thymeleaf) endpoint, but
     * GlobalExceptionHandler is a @RestControllerAdvice that applies
     * application-wide. An uncaught exception here would render as a
     * raw JSON ApiResponse body instead of the branded "error" HTML
     * page every other view in this rating/payment/completion flow
     * uses.
     */
    private String getAuthenticatedUserName(Model model) {

        org.springframework.security.core.Authentication
                authentication =
                org.springframework.security.core.context
                        .SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            model.addAttribute(
                    "message",
                    "Please login to continue."
            );

            return null;
        }

        return authentication.getName();
    }
}
