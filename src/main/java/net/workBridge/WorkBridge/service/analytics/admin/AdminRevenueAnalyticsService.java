package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminRevenueAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class AdminRevenueAnalyticsService {

    @Autowired
    private MongoTemplate mongoTemplate;


    // ----------------------------------------------------
    // Revenue Analytics
    // ----------------------------------------------------

    /*
     * The filtering (successful payment, a real non-negative price,
     * a real completion date) is now pushed to the database query
     * instead of findAll() + Java-side filtering - this is the part
     * that's safe to move, since it only changes WHERE eligible
     * documents get selected, not how revenue is summed.
     *
     * The sum itself deliberately still uses DateBucketHelper in
     * Java rather than a MongoDB $group/$sum aggregation pipeline -
     * for a revenue figure, getting an untested aggregation stage
     * wrong is a real business risk, and I can't compile or run
     * this to verify one. This is the more conservative choice:
     * real, meaningful speedup (only paid requests get loaded, not
     * every request ever created) without betting a money figure on
     * aggregation syntax I can't test.
     *
     * "SUCCESS" match stays case-insensitive via regex, exactly
     * matching the original equalsIgnoreCase("SUCCESS") check.
     */
    public AdminRevenueAnalyticsResponse getRevenueAnalytics() {

        AdminRevenueAnalyticsResponse response =
                new AdminRevenueAnalyticsResponse();

        Query eligibleQuery =
                Query.query(
                        Criteria.where("paymentStatus")
                                .regex(Pattern.compile("^SUCCESS$", Pattern.CASE_INSENSITIVE))
                                .and("finalPrice").gte(0.0)
                                .and("completedAt").ne(null)
                );

        List<ServiceRequest> eligibleRequests =
                mongoTemplate.find(eligibleQuery, ServiceRequest.class);

        double totalRevenue =
                eligibleRequests.stream()
                        .mapToDouble(request -> request.getFinalPrice().doubleValue())
                        .sum();

        DateBucketHelper.BucketTotals totals =
                DateBucketHelper.bucketByDate(
                        eligibleRequests,
                        request -> getPaymentDate(request).toLocalDate(),
                        request -> request.getFinalPrice().doubleValue()
                );

        response.setTodayRevenue(
                round(totals.today)
        );

        response.setWeeklyRevenue(
                round(totals.thisWeek)
        );

        response.setMonthlyRevenue(
                round(totals.thisMonth)
        );

        response.setYearlyRevenue(
                round(totals.thisYear)
        );

        response.setTotalRevenue(
                round(totalRevenue)
        );

        return response;

    }


    // ----------------------------------------------------
    // Get Payment Date
    // ----------------------------------------------------

    private LocalDateTime getPaymentDate(
            ServiceRequest request
    ) {

        return request.getCompletedAt();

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
