package net.workBridge.WorkBridge.controller.analytics.worker;

import net.workBridge.WorkBridge.dto.analytics.worker.WorkerEarningResponse;
import net.workBridge.WorkBridge.dto.analytics.worker.WorkerPerformanceResponse;
import net.workBridge.WorkBridge.dto.analytics.worker.WorkerRatingAnalyticsResponse;
import net.workBridge.WorkBridge.dto.analytics.worker.WorkerServiceAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.worker.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import net.workBridge.WorkBridge.entity.rating.Rating;

@RestController
@RequestMapping("/worker")
public class WorkerAnalyticsController {

    @Autowired
    private WorkerEarningAnalyticsService
            workerEarningAnalyticsService;

    @Autowired
    private WorkerJobAnalyticsService workerJobAnalyticsService;

    @Autowired
    private WorkerPerformanceAnalyticsService
            workerPerformanceAnalyticsService;

    @Autowired
    private WorkerRatingAnalyticsService
            workerRatingAnalyticsService;

    @Autowired
    private WorkerServiceAnalyticsService
            workerServiceAnalyticsService;

    // ----------------------------------------------------
    // Today's Earnings
    // ----------------------------------------------------

    @GetMapping("/analytics/earnings/today")
    public WorkerEarningResponse getTodayEarnings() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerEarningAnalyticsService
                .getTodayEarnings(
                        authentication.getName()
                );

    }


    // ----------------------------------------------------
// Weekly Earnings
// ----------------------------------------------------

    @GetMapping("/analytics/earnings/weekly")
    public WorkerEarningResponse getWeeklyEarnings() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerEarningAnalyticsService
                .getWeeklyEarnings(
                        authentication.getName()
                );

    }


// ----------------------------------------------------
// Monthly Earnings
// ----------------------------------------------------

    @GetMapping("/analytics/earnings/monthly")
    public WorkerEarningResponse getMonthlyEarnings() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerEarningAnalyticsService
                .getMonthlyEarnings(
                        authentication.getName()
                );

    }


// ----------------------------------------------------
// Yearly Earnings
// ----------------------------------------------------

    @GetMapping("/analytics/earnings/yearly")
    public WorkerEarningResponse getYearlyEarnings() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerEarningAnalyticsService
                .getYearlyEarnings(
                        authentication.getName()
                );

    }


// ----------------------------------------------------
// Total Earnings
// ----------------------------------------------------

    @GetMapping("/analytics/earnings/total")
    public WorkerEarningResponse getTotalEarnings() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerEarningAnalyticsService
                .getTotalEarnings(
                        authentication.getName()
                );

    }


    @GetMapping("/analytics/jobs/pending")
    public Long getPendingJobs() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerJobAnalyticsService
                .getPendingJobs(
                        authentication.getName()
                );

    }


    @GetMapping("/analytics/jobs/accepted")
    public Long getAcceptedJobs() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerJobAnalyticsService
                .getAcceptedJobs(
                        authentication.getName()
                );

    }


    @GetMapping("/analytics/jobs/work-started")
    public Long getWorkStartedJobs() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerJobAnalyticsService
                .getWorkStartedJobs(
                        authentication.getName()
                );

    }


    @GetMapping("/analytics/jobs/completed")
    public Long getCompletedJobs() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerJobAnalyticsService
                .getCompletedJobs(
                        authentication.getName()
                );

    }


    @GetMapping("/analytics/jobs/cancelled")
    public Long getCancelledJobs() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerJobAnalyticsService
                .getCancelledJobs(
                        authentication.getName()
                );

    }


    @GetMapping("/analytics/jobs/closed")
    public Long getClosedJobs() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerJobAnalyticsService
                .getClosedJobs(
                        authentication.getName()
                );

    }


    // ----------------------------------------------------
// Performance Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/performance")
    public WorkerPerformanceResponse getPerformance() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerPerformanceAnalyticsService
                .getPerformance(
                        authentication.getName()
                );

    }


    // ----------------------------------------------------
// Rating Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/ratings")
    public WorkerRatingAnalyticsResponse getRatingAnalytics() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerRatingAnalyticsService
                .getRatingAnalytics(
                        authentication.getName()
                );

    }


    // ----------------------------------------------------
// Service Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/services")
    public WorkerServiceAnalyticsResponse getServiceAnalytics() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return workerServiceAnalyticsService
                .getServiceAnalytics(
                        authentication.getName()
                );

    }

}
