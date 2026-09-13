package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPricingAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminPricingAnalyticsService {

    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    // ====================================================
    // PRICING ANALYTICS
    // ====================================================

    public AdminPricingAnalyticsResponse
    getPricingAnalytics() {

        AdminPricingAnalyticsResponse response =
                new AdminPricingAnalyticsResponse();


        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        if (requests == null ||
                requests.isEmpty()) {

            setEmptyResponse(
                    response
            );

            return response;
        }


        double total = 0.0;

        double highest =
                Double.NEGATIVE_INFINITY;

        double lowest =
                Double.POSITIVE_INFINITY;


        int count = 0;


        // ------------------------------------------------
        // PROCESS PRICES
        // ------------------------------------------------

        for (ServiceRequest request :
                requests) {

            if (request == null) {

                continue;
            }


            Double price =
                    request.getFinalPrice();


            if (price == null) {

                continue;
            }


            /*
             * Ignore invalid monetary values.
             */
            if (!Double.isFinite(price) ||
                    price < 0.0) {

                continue;
            }


            total += price;


            if (price > highest) {

                highest = price;
            }


            if (price < lowest) {

                lowest = price;
            }


            count++;
        }


        // ------------------------------------------------
        // No valid prices
        // ------------------------------------------------

        if (count == 0) {

            setEmptyResponse(
                    response
            );

            return response;
        }


        // ------------------------------------------------
        // Average
        // ------------------------------------------------

        double average =
                total / count;


        response.setAverageServicePrice(
                round(
                        average
                )
        );


        response.setHighestServicePrice(
                round(
                        highest
                )
        );


        response.setLowestServicePrice(
                round(
                        lowest
                )
        );


        return response;
    }


    // ====================================================
    // EMPTY RESPONSE
    // ====================================================

    private void setEmptyResponse(
            AdminPricingAnalyticsResponse response
    ) {

        response.setAverageServicePrice(
                0.0
        );


        response.setHighestServicePrice(
                0.0
        );


        response.setLowestServicePrice(
                0.0
        );
    }


    // ====================================================
    // ROUND VALUE
    // ====================================================

    private Double round(
            Double value
    ) {

        if (value == null ||
                !Double.isFinite(value)) {

            return 0.0;
        }


        return MathUtils.round2(
                value
        );
    }
}
