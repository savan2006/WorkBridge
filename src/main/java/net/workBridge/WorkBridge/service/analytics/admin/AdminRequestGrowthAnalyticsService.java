package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminRequestGrowthResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AdminRequestGrowthAnalyticsService {

    @Autowired
    private MongoTemplate mongoTemplate;


    // ----------------------------------------------------
    // Request Growth Analytics
    // ----------------------------------------------------

    /*
     * Converted from findAll() + DateBucketHelper to indexed
     * count() queries - same boundary logic as
     * AdminUserGrowthAnalyticsService (the first service converted),
     * verified byte-for-byte identical to this one's original logic
     * back in Part 4. ServiceRequest.createdAt is now @Indexed
     * standalone (see ServiceRequest.java) since the existing
     * status+createdAt compound index doesn't serve a plain
     * date-range query with no status filter.
     */
    public AdminRequestGrowthResponse getRequestGrowthAnalytics() {

        AdminRequestGrowthResponse response =
                new AdminRequestGrowthResponse();

        LocalDate today =
                LocalDate.now();

        LocalDate startOfWeek =
                today.with(DayOfWeek.MONDAY);

        LocalDate startOfMonth =
                today.withDayOfMonth(1);

        LocalDate startOfYear =
                today.withDayOfYear(1);

        LocalDateTime upperBoundExclusive =
                today.plusDays(1).atStartOfDay();

        response.setDailyRequests(
                countCreatedInRange(today.atStartOfDay(), upperBoundExclusive)
        );

        response.setWeeklyRequests(
                countCreatedInRange(startOfWeek.atStartOfDay(), upperBoundExclusive)
        );

        response.setMonthlyRequests(
                countCreatedInRange(startOfMonth.atStartOfDay(), upperBoundExclusive)
        );

        response.setYearlyRequests(
                countCreatedInRange(startOfYear.atStartOfDay(), upperBoundExclusive)
        );

        return response;

    }


    private long countCreatedInRange(
            LocalDateTime inclusiveStart,
            LocalDateTime exclusiveEnd
    ) {

        Query query =
                Query.query(
                        Criteria.where("createdAt")
                                .gte(inclusiveStart)
                                .lt(exclusiveEnd)
                );

        return mongoTemplate.count(
                query,
                ServiceRequest.class
        );
    }

}
