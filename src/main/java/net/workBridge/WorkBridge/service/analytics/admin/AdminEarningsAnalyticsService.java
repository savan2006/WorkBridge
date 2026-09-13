package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminEarningsAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.worker.Worker;

@Service
public class AdminEarningsAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ----------------------------------------------------
    // Platform Fee
    // ----------------------------------------------------

    private static final double PLATFORM_FEE_PERCENT = 10.0;


    // ----------------------------------------------------
    // Earnings Analytics
    // ----------------------------------------------------

    public AdminEarningsAnalyticsResponse
    getEarningsAnalytics() {

        AdminEarningsAnalyticsResponse response =
                new AdminEarningsAnalyticsResponse();


        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        double totalJobPrice = 0.0;

        double platformEarnings = 0.0;

        double workerEarnings = 0.0;

        double highestJobPrice = 0.0;

        double lowestJobPrice =
                Double.MAX_VALUE;

        int validJobs = 0;


        // ------------------------------------------------
        // Process Requests
        // ------------------------------------------------

        for (ServiceRequest request :
                requests) {

            // Only successfully completed/paid jobs
            if (!isValidJob(request)) {

                continue;
            }


            if (request.getFinalPrice() == null) {

                continue;
            }


            Double jobPrice =
                    request.getFinalPrice();


            if (!Double.isFinite(jobPrice) ||
                    jobPrice < 0.0) {

                continue;
            }


            // --------------------------------------------
            // Total Job Price
            // --------------------------------------------

            totalJobPrice += jobPrice;

            validJobs++;


            // --------------------------------------------
            // Highest Job Price
            // --------------------------------------------

            if (jobPrice > highestJobPrice) {

                highestJobPrice =
                        jobPrice;
            }


            // --------------------------------------------
            // Lowest Job Price
            // --------------------------------------------

            if (jobPrice < lowestJobPrice) {

                lowestJobPrice =
                        jobPrice;
            }


            // --------------------------------------------
            // Platform Earnings
            // --------------------------------------------

            double platformFee =
                    jobPrice *
                            PLATFORM_FEE_PERCENT /
                            100.0;


            platformEarnings +=
                    platformFee;


            // --------------------------------------------
            // Worker Earnings
            // --------------------------------------------

            double workerAmount =
                    jobPrice -
                            platformFee;


            workerEarnings +=
                    workerAmount;
        }


        // ------------------------------------------------
        // No Valid Jobs
        // ------------------------------------------------

        if (validJobs == 0) {

            response.setPlatformEarnings(
                    0.0
            );


            response.setWorkerEarnings(
                    0.0
            );


            response.setAverageJobPrice(
                    0.0
            );


            response.setHighestJobPrice(
                    0.0
            );


            response.setLowestJobPrice(
                    0.0
            );


            return response;
        }


        // ------------------------------------------------
        // Average Job Price
        // ------------------------------------------------

        double averageJobPrice =
                totalJobPrice /
                        validJobs;


        response.setPlatformEarnings(
                round(
                        platformEarnings
                )
        );


        response.setWorkerEarnings(
                round(
                        workerEarnings
                )
        );


        response.setAverageJobPrice(
                round(
                        averageJobPrice
                )
        );


        response.setHighestJobPrice(
                round(
                        highestJobPrice
                )
        );


        response.setLowestJobPrice(
                round(
                        lowestJobPrice
                )
        );


        return response;
    }


    // ----------------------------------------------------
    // Valid Job
    // ----------------------------------------------------

    private boolean isValidJob(
            ServiceRequest request
    ) {

        if (request == null) {

            return false;
        }


        /*
         * Earnings should include only jobs where:
         *
         * 1. Work has actually been completed.
         * 2. Payment has actually succeeded.
         * 3. The final price is a valid non-negative number.
         */

        if (request.getCompletedAt() == null) {

            return false;
        }


        if (!"SUCCESS".equalsIgnoreCase(
                request.getPaymentStatus()
        )) {

            return false;
        }


        Double finalPrice =
                request.getFinalPrice();


        if (finalPrice == null ||
                !Double.isFinite(finalPrice) ||
                finalPrice < 0.0) {

            return false;
        }


        return true;
    }


    // ----------------------------------------------------
    // Round Amount
    // ----------------------------------------------------

    private Double round(
            Double value
    ) {

        return MathUtils.round2(
                value
        );
    }
}
