package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminUserGrowthResponse;
import net.workBridge.WorkBridge.entity.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AdminUserGrowthAnalyticsService {

    @Autowired
    private MongoTemplate mongoTemplate;


    // ----------------------------------------------------
    // User Growth Analytics
    // ----------------------------------------------------

    /*
     * Rewritten from findAll() + in-memory bucketing to four indexed
     * count() queries — this was the first of the .findAll()-based
     * analytics services converted, specifically chosen because its
     * logic (via DateBucketHelper) was the most precisely understood
     * of all of them.
     *
     * Same today/week/month/year semantics as before, verified
     * boundary-for-boundary against the original LocalDate-based
     * comparison logic:
     *   - original: date.equals(today) / !date.isBefore(X) &&
     *     !date.isAfter(today), comparing whole LocalDates
     *   - here: createdAt >= X.atStartOfDay() AND
     *     createdAt < (today + 1 day).atStartOfDay()
     * The exclusive upper bound of "tomorrow's start" is what
     * correctly captures all of today, matching !isAfter(today)
     * exactly rather than cutting off partway through the day.
     *
     * A null createdAt was skipped by the original code; a range
     * comparison here naturally excludes it too (null never
     * satisfies gte/lt), so no separate null check is needed.
     *
     * createdAt is now @Indexed on User (see User.java) — without
     * that index, these queries would still scan the full
     * collection just like findAll() did.
     */
    public AdminUserGrowthResponse getUserGrowthAnalytics() {

        AdminUserGrowthResponse response =
                new AdminUserGrowthResponse();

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

        long newUsersToday =
                countCreatedInRange(
                        today.atStartOfDay(),
                        upperBoundExclusive
                );

        long weeklyUsers =
                countCreatedInRange(
                        startOfWeek.atStartOfDay(),
                        upperBoundExclusive
                );

        long monthlyUsers =
                countCreatedInRange(
                        startOfMonth.atStartOfDay(),
                        upperBoundExclusive
                );

        long yearlyUsers =
                countCreatedInRange(
                        startOfYear.atStartOfDay(),
                        upperBoundExclusive
                );

        response.setNewUsersToday(
                newUsersToday
        );

        response.setWeeklyUsers(
                weeklyUsers
        );

        response.setMonthlyUsers(
                monthlyUsers
        );

        response.setYearlyUsers(
                yearlyUsers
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
                User.class
        );
    }

}
