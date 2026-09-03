package net.workBridge.WorkBridge.mapper.admin;

import net.workBridge.WorkBridge.dto.admin.AdminRequestResponse;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AdminRequestMapper {

    @Autowired
    private RatingRepository ratingRepository;

    public AdminRequestResponse convert(
            ServiceRequest request
    ) {

        AdminRequestResponse response =
                new AdminRequestResponse();


        if (request.getId() != null) {

            response.setId(
                    request.getId()
                            .toHexString()
            );
        }


        response.setUserName(
                request.getUserName()
        );


        response.setServiceName(
                request.getServiceName()
        );


        response.setDescription(
                request.getDescription()
        );


        response.setWorkerName(
                request.getWorkerName()
        );


        if (request.getStatus()
                != null) {

            response.setStatus(
                    request.getStatus()
                            .name()
            );
        }


        response.setWorkerPrice(
                request.getWorkerPrice()
        );


        response.setPlatformCharge(
                request.getPlatformCharge()
        );


        response.setFinalPrice(
                request.getFinalPrice()
        );


        if (request.getAcceptedWorkerId()
                != null) {

            response.setAcceptedWorkerId(
                    request.getAcceptedWorkerId()
                            .toHexString()
            );
        }


        response.setOtpVerified(
                request.getOtpVerifiedAt()
                        != null
        );


        response.setPaymentCompleted(
                "SUCCESS".equals(
                        request.getPaymentStatus()
                )
        );


        if (request.getId() != null) {

            Rating rating =
                    ratingRepository
                            .findByServiceRequestId(
                                    request.getId()
                            );


            if (rating != null) {

                if (rating.getRating()
                        != null) {

                    response.setRating(
                            rating.getRating()
                                    .doubleValue()
                    );
                }


                response.setReview(
                        rating.getReview()
                );
            }
        }


        if (request.getCreatedAt()
                != null) {

            response.setCreatedAt(
                    request.getCreatedAt()
                            .toString()
            );
        }


        if (request.getUpdatedAt()
                != null) {

            response.setUpdatedAt(
                    request.getUpdatedAt()
                            .toString()
            );
        }


        return response;
    }
}
