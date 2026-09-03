package net.workBridge.WorkBridge.controller.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminDashboardResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminDashboardAnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminServiceStatisticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminServiceAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRecentActivityResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminRecentActivityAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminCompletionAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminCompletionAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminPricingAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminPricingAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminTimeAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminTimeAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerRankingsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminWorkerAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerPerformanceResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminWorkerPerformanceAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerStatusResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminWorkerStatusAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerLocationResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminWorkerLocationAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRevenueAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminRevenueAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminEarningsAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminEarningsAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminPaymentAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRevenueReportsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminRevenueReportsAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminUserGrowthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminUserGrowthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerGrowthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminWorkerGrowthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRequestGrowthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminRequestGrowthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminJobGrowthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminJobGrowthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminRatingGrowthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminRatingGrowthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminPlatformGrowthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminPlatformGrowthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminPlatformHealthResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminPlatformHealthAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminGeographyResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminGeographyAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminProfessionAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminProfessionAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminTrendAnalyticsResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminTrendAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentRiskResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminPaymentRiskAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerRiskResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminWorkerRiskAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminUserRiskResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminUserRiskAnalyticsService;
import net.workBridge.WorkBridge.dto.analytics.admin.AdminSystemRiskResponse;
import net.workBridge.WorkBridge.service.analytics.admin.AdminSystemRiskAnalyticsService;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;


@RestController
@RequestMapping("/admin")
public class AdminAnalyticsController {

    @Autowired
    private AdminDashboardAnalyticsService adminDashboardAnalyticsService;

    @Autowired
    private AdminServiceAnalyticsService
            adminServiceAnalyticsService;

    @Autowired
    private AdminRecentActivityAnalyticsService
            adminRecentActivityAnalyticsService;

    @Autowired
    private AdminCompletionAnalyticsService
            adminCompletionAnalyticsService;

    @Autowired
    private AdminPricingAnalyticsService
            adminPricingAnalyticsService;

    @Autowired
    private AdminTimeAnalyticsService
            adminTimeAnalyticsService;

    @Autowired
    private AdminWorkerAnalyticsService
            adminWorkerAnalyticsService;

    @Autowired
    private AdminWorkerPerformanceAnalyticsService
            adminWorkerPerformanceAnalyticsService;

    @Autowired
    private AdminWorkerStatusAnalyticsService
            adminWorkerStatusAnalyticsService;

    @Autowired
    private AdminWorkerLocationAnalyticsService
            adminWorkerLocationAnalyticsService;

    @Autowired
    private AdminRevenueAnalyticsService
            adminRevenueAnalyticsService;

    @Autowired
    private AdminEarningsAnalyticsService
            adminEarningsAnalyticsService;

    @Autowired
    private AdminPaymentAnalyticsService
            adminPaymentAnalyticsService;

    @Autowired
    private AdminRevenueReportsAnalyticsService
            adminRevenueReportsAnalyticsService;

    @Autowired
    private AdminUserGrowthAnalyticsService
            adminUserGrowthAnalyticsService;

    @Autowired
    private AdminWorkerGrowthAnalyticsService
            adminWorkerGrowthAnalyticsService;

    @Autowired
    private AdminRequestGrowthAnalyticsService
            adminRequestGrowthAnalyticsService;

    @Autowired
    private AdminJobGrowthAnalyticsService
            adminJobGrowthAnalyticsService;


    @Autowired
    private AdminRatingGrowthAnalyticsService
            adminRatingGrowthAnalyticsService;


    @Autowired
    private AdminPlatformGrowthAnalyticsService
            adminPlatformGrowthAnalyticsService;

    @Autowired
    private AdminPlatformHealthAnalyticsService
            adminPlatformHealthAnalyticsService;

    @Autowired
    private AdminGeographyAnalyticsService
            adminGeographyAnalyticsService;

    @Autowired
    private AdminProfessionAnalyticsService
            adminProfessionAnalyticsService;

    @Autowired
    private AdminTrendAnalyticsService
            adminTrendAnalyticsService;

    @Autowired
    private AdminPaymentRiskAnalyticsService
            adminPaymentRiskAnalyticsService;

    @Autowired
    private AdminWorkerRiskAnalyticsService
            adminWorkerRiskAnalyticsService;


    @Autowired
    private AdminUserRiskAnalyticsService
            adminUserRiskAnalyticsService;

    @Autowired
    private AdminSystemRiskAnalyticsService
            adminSystemRiskAnalyticsService;


    // ----------------------------------------------------
    // Dashboard Overview
    // ----------------------------------------------------

    @GetMapping("/analytics/dashboard")
    public AdminDashboardResponse getDashboard() {

        return adminDashboardAnalyticsService.getDashboard();

    }


    // ----------------------------------------------------
// Service Statistics
// ----------------------------------------------------

    @GetMapping("/analytics/services/statistics")
    public AdminServiceStatisticsResponse getServiceStatistics() {

        return adminServiceAnalyticsService
                .getServiceStatistics();

    }


    // ----------------------------------------------------
// Recent Activity
// ----------------------------------------------------

    @GetMapping("/analytics/recent-activity")
    public AdminRecentActivityResponse getRecentActivity() {

        return adminRecentActivityAnalyticsService
                .getRecentActivity();

    }


    // ----------------------------------------------------
// Completion Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/completion")
    public AdminCompletionAnalyticsResponse
    getCompletionAnalytics() {

        return adminCompletionAnalyticsService
                .getCompletionAnalytics();

    }


    // ----------------------------------------------------
// Pricing Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/pricing")
    public AdminPricingAnalyticsResponse getPricingAnalytics() {

        return adminPricingAnalyticsService
                .getPricingAnalytics();

    }


    // ----------------------------------------------------
// Time Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/time")
    public AdminTimeAnalyticsResponse getTimeAnalytics() {

        return adminTimeAnalyticsService
                .getTimeAnalytics();

    }


    // ----------------------------------------------------
// Worker Rankings
// ----------------------------------------------------

    @GetMapping("/analytics/workers/rankings")
    public AdminWorkerRankingsResponse getWorkerRankings() {

        return adminWorkerAnalyticsService
                .getWorkerRankings();

    }


    // ----------------------------------------------------
// Worker Performance
// ----------------------------------------------------

    @GetMapping("/analytics/workers/performance")
    public AdminWorkerPerformanceResponse
    getWorkerPerformance() {

        return adminWorkerPerformanceAnalyticsService
                .getWorkerPerformance();

    }


    // ----------------------------------------------------
// Worker Status
// ----------------------------------------------------

    @GetMapping("/analytics/workers/status")
    public AdminWorkerStatusResponse getWorkerStatus() {

        return adminWorkerStatusAnalyticsService
                .getWorkerStatus();

    }


    // ----------------------------------------------------
// Worker Location Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/workers/location")
    public AdminWorkerLocationResponse getWorkerLocationAnalytics() {

        return adminWorkerLocationAnalyticsService
                .getWorkerLocationAnalytics();

    }


    // ----------------------------------------------------
// Revenue Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/revenue")
    public AdminRevenueAnalyticsResponse getRevenueAnalytics() {

        return adminRevenueAnalyticsService
                .getRevenueAnalytics();

    }


    // ----------------------------------------------------
// Earnings Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/earnings")
    public AdminEarningsAnalyticsResponse getEarningsAnalytics() {

        return adminEarningsAnalyticsService
                .getEarningsAnalytics();

    }


    // ----------------------------------------------------
// Payment Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/payments")
    public AdminPaymentAnalyticsResponse getPaymentAnalytics() {

        return adminPaymentAnalyticsService
                .getPaymentAnalytics();

    }


    // ----------------------------------------------------
// Revenue Reports
// ----------------------------------------------------

    @GetMapping("/analytics/revenue/reports")
    public AdminRevenueReportsResponse getRevenueReports() {

        return adminRevenueReportsAnalyticsService
                .getRevenueReports();

    }


    // ----------------------------------------------------
// User Growth Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/growth/users")
    public AdminUserGrowthResponse getUserGrowthAnalytics() {

        return adminUserGrowthAnalyticsService
                .getUserGrowthAnalytics();

    }


    // ----------------------------------------------------
// Worker Growth Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/growth/workers")
    public AdminWorkerGrowthResponse getWorkerGrowthAnalytics() {

        return adminWorkerGrowthAnalyticsService
                .getWorkerGrowthAnalytics();

    }


    // ----------------------------------------------------
// Request Growth Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/growth/requests")
    public AdminRequestGrowthResponse getRequestGrowthAnalytics() {

        return adminRequestGrowthAnalyticsService
                .getRequestGrowthAnalytics();

    }


    // ----------------------------------------------------
// Job Growth Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/growth/jobs")
    public AdminJobGrowthResponse getJobGrowthAnalytics() {

        return adminJobGrowthAnalyticsService
                .getJobGrowthAnalytics();

    }


    // ----------------------------------------------------
// Rating Growth Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/growth/ratings")
    public AdminRatingGrowthResponse getRatingGrowthAnalytics() {

        return adminRatingGrowthAnalyticsService
                .getRatingGrowthAnalytics();

    }


    // ----------------------------------------------------
// Platform Growth Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/growth/platform")
    public AdminPlatformGrowthResponse getPlatformGrowthAnalytics() {

        return adminPlatformGrowthAnalyticsService
                .getPlatformGrowthAnalytics();

    }


    // ----------------------------------------------------
// Platform Health
// ----------------------------------------------------

    @GetMapping("/analytics/platform/health")
    public AdminPlatformHealthResponse getPlatformHealth() {

        return adminPlatformHealthAnalyticsService
                .getPlatformHealth();

    }


    // ----------------------------------------------------
// Geography Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/platform/geography")
    public AdminGeographyResponse getGeographyAnalytics() {

        return adminGeographyAnalyticsService
                .getGeographyAnalytics();

    }


    // ----------------------------------------------------
// Profession Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/platform/services/professions")
    public AdminProfessionAnalyticsResponse
    getProfessionAnalytics() {

        return adminProfessionAnalyticsService
                .getProfessionAnalytics();

    }


    // ----------------------------------------------------
// Trend Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/platform/trends")
    public AdminTrendAnalyticsResponse getTrendAnalytics() {

        return adminTrendAnalyticsService
                .getTrendAnalytics();

    }

    // ----------------------------------------------------
// Payment Risk Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/security/payments")
    public AdminPaymentRiskResponse getPaymentRiskAnalytics() {

        return adminPaymentRiskAnalyticsService
                .getPaymentRiskAnalytics();

    }


    // ----------------------------------------------------
// Worker Risk Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/security/workers")
    public AdminWorkerRiskResponse getWorkerRiskAnalytics() {

        return adminWorkerRiskAnalyticsService
                .getWorkerRiskAnalytics();

    }


    // ----------------------------------------------------
// User Risk Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/security/users")
    public AdminUserRiskResponse getUserRiskAnalytics() {

        return adminUserRiskAnalyticsService
                .getUserRiskAnalytics();

    }


    // ----------------------------------------------------
// System Risk Analytics
// ----------------------------------------------------

    @GetMapping("/analytics/security/system")
    public AdminSystemRiskResponse getSystemRiskAnalytics() {

        return adminSystemRiskAnalyticsService
                .getSystemRiskAnalytics();

    }




}
