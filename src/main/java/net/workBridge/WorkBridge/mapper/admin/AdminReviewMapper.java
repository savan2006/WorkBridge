package net.workBridge.WorkBridge.mapper.admin;

import net.workBridge.WorkBridge.dto.admin.AdminReviewResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AdminReviewMapper {

    @Autowired
    private WorkerRepository workerRepository;

    public AdminReviewResponse convertToResponse(
            Rating rating
    ) {

        AdminReviewResponse response =
                new AdminReviewResponse();


        if (rating.getId() != null) {

            response.setReviewId(
                    rating.getId().toHexString()
            );
        }


        if (rating.getServiceRequestId() != null) {

            response.setRequestId(
                    rating.getServiceRequestId()
                            .toHexString()
            );
        }


        if (rating.getWorkerId() != null) {

            response.setWorkerId(
                    rating.getWorkerId()
                            .toHexString()
            );

            Worker worker =
                    workerRepository.findById(
                            rating.getWorkerId()
                    ).orElse(null);

            if (worker != null) {

                response.setWorkerName(
                        worker.getUserName()
                );
            }
        }


        response.setUserName(
                rating.getUserName()
        );

        response.setRating(
                rating.getRating()
        );

        response.setReview(
                rating.getReview()
        );


        if (rating.getCreatedAt() != null) {

            response.setCreatedAt(
                    rating.getCreatedAt().toString()
            );
        }

        return response;
    }
}
