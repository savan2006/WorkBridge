package net.workBridge.WorkBridge.service.analytics.worker;

import net.workBridge.WorkBridge.dto.analytics.worker.WorkerEarningResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

import java.time.LocalDate;
import java.util.List;

@Service
public class WorkerEarningAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    // ----------------------------------------------------
    // Today's Earnings
    // ----------------------------------------------------

    public WorkerEarningResponse getTodayEarnings(String userName) {

        LocalDateTime startDate =
                LocalDate.now().atStartOfDay();

        LocalDateTime endDate =
                LocalDateTime.now();

        return calculateEarnings(
                userName,
                startDate,
                endDate
        );

    }


    // ----------------------------------------------------
// Common Earnings Calculator
// ----------------------------------------------------

    private WorkerEarningResponse calculateEarnings(

            String userName,

            LocalDateTime startDate,

            LocalDateTime endDate

    ) {

        Worker worker =
                workerRepository.findByUserName(
                        userName
                );

        WorkerEarningResponse response =
                new WorkerEarningResponse();

        if (worker == null) {

            response.setEarnings(0.0);
            response.setCompletedJobs(0);
            response.setAverageJobValue(0.0);

            return response;

        }

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();

        double earnings = 0;

        int completedJobs = 0;

        for (ServiceRequest request : requests) {

            if (request.getAcceptedWorkerId() == null) {

                continue;

            }

            if (!request.getAcceptedWorkerId().equals(
                    worker.getId()
            )) {

                continue;

            }

            if (request.getCompletedAt() == null) {

                continue;

            }

            if (request.getCompletedAt().isBefore(startDate) ||
                    request.getCompletedAt().isAfter(endDate)) {

                continue;

            }

            if (!"SUCCESS".equalsIgnoreCase(
                    request.getPaymentStatus()
            )) {

                continue;

            }

            if (request.getWorkerPrice() == null) {

                continue;

            }

            earnings += request.getWorkerPrice();

            completedJobs++;

        }

        response.setEarnings(
                Math.round(earnings * 100.0) / 100.0
        );

        response.setCompletedJobs(
                completedJobs
        );

        if (completedJobs == 0) {

            response.setAverageJobValue(0.0);

        } else {

            response.setAverageJobValue(

                    Math.round(

                            (earnings / completedJobs)
                                    * 100.0

                    ) / 100.0

            );

        }

        return response;

    }


    // ----------------------------------------------------
// Weekly Earnings
// ----------------------------------------------------

    public WorkerEarningResponse getWeeklyEarnings(
            String userName
    ) {

        LocalDateTime startDate =
                LocalDate.now()
                        .minusDays(6)
                        .atStartOfDay();

        LocalDateTime endDate =
                LocalDateTime.now();

        return calculateEarnings(

                userName,

                startDate,

                endDate

        );

    }


    // ----------------------------------------------------
// Monthly Earnings
// ----------------------------------------------------

    public WorkerEarningResponse getMonthlyEarnings(
            String userName
    ) {

        LocalDateTime startDate =
                LocalDate.now()
                        .withDayOfMonth(1)
                        .atStartOfDay();

        LocalDateTime endDate =
                LocalDateTime.now();

        return calculateEarnings(

                userName,

                startDate,

                endDate

        );

    }


    // ----------------------------------------------------
// Yearly Earnings
// ----------------------------------------------------

    public WorkerEarningResponse getYearlyEarnings(
            String userName
    ) {

        LocalDateTime startDate =
                LocalDate.now()
                        .withDayOfYear(1)
                        .atStartOfDay();

        LocalDateTime endDate =
                LocalDateTime.now();

        return calculateEarnings(

                userName,

                startDate,

                endDate

        );

    }


    // ----------------------------------------------------
// Total Earnings
// ----------------------------------------------------

    public WorkerEarningResponse getTotalEarnings(
            String userName
    ) {

        return calculateEarnings(

                userName,

                LocalDateTime.MIN,

                LocalDateTime.now()

        );

    }


}
