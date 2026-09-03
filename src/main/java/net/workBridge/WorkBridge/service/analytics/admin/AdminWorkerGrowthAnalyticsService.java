package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerGrowthResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AdminWorkerGrowthAnalyticsService {

    @Autowired
    private MongoTemplate mongoTemplate;


    // ----------------------------------------------------
    // Worker Growth Analytics
    // ----------------------------------------------------

    /*
     * Converted from findAll() + DateBucketHelper to indexed
     * count() queries for the first three metrics - same boundary
     * logic verified in the earlier conversions. The fourth metric
     * (verifiedWorkerGrowth) was deliberately kept separate from the
     * shared helper back in Part 4 since it isn't a pure date-bucket
     * count - it's "verified AND created this month" - so it stays
     * its own query here too, just now as an indexed count() instead
     * of a findAll() + loop. Worker.createdAt is now @Indexed (see
     * Worker.java).
     */
    public AdminWorkerGrowthResponse getWorkerGrowthAnalytics() {

        AdminWorkerGrowthResponse response =
                new AdminWorkerGrowthResponse();

        LocalDate today =
                LocalDate.now();

        LocalDate startOfWeek =
                today.with(DayOfWeek.MONDAY);

        LocalDate startOfMonth =
                today.withDayOfMonth(1);

        LocalDateTime upperBoundExclusive =
                today.plusDays(1).atStartOfDay();

        response.setNewWorkersToday(
                countCreatedInRange(today.atStartOfDay(), upperBoundExclusive)
        );

        response.setWeeklyWorkers(
                countCreatedInRange(startOfWeek.atStartOfDay(), upperBoundExclusive)
        );

        response.setMonthlyWorkers(
                countCreatedInRange(startOfMonth.atStartOfDay(), upperBoundExclusive)
        );

        // ------------------------------------------------
        // Verified Worker Growth
        // ------------------------------------------------

        Query verifiedGrowthQuery =
                Query.query(
                        Criteria.where("verified").is(true)
                                .and("createdAt")
                                .gte(startOfMonth.atStartOfDay())
                                .lt(upperBoundExclusive)
                );

        long verifiedWorkerGrowth =
                mongoTemplate.count(verifiedGrowthQuery, Worker.class);

        response.setVerifiedWorkerGrowth(
                verifiedWorkerGrowth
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
                Worker.class
        );
    }

}
