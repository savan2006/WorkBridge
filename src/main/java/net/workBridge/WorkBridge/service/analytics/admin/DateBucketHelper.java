package net.workBridge.WorkBridge.service.analytics.admin;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/*
 * Several admin analytics services each rebuilt the same "how much
 * happened today vs this week vs this month vs this year" calculation
 * from scratch — AdminRequestGrowthAnalyticsService and
 * AdminRevenueAnalyticsService were verified byte-for-byte identical
 * in this part of their logic (revenue sums instead of counts,
 * otherwise the same). This pulls that one calculation into a single
 * place.
 *
 * AdminUserGrowthAnalyticsService used to be a third caller here,
 * but has since been rewritten to use indexed MongoDB count()
 * queries directly instead of findAll() + in-memory bucketing — the
 * first service converted as part of the broader aggregation
 * rewrite. The others will move the same way over time; this helper
 * still serves whichever ones haven't been converted yet.
 *
 * Filtering which items are eligible in the first place (e.g. "only
 * successful payments") stays in the calling service — this helper
 * only does the date bucketing, since that's the part that was
 * actually duplicated.
 */
public class DateBucketHelper {

    public static class BucketTotals {

        public final double today;
        public final double thisWeek;
        public final double thisMonth;
        public final double thisYear;

        public BucketTotals(
                double today,
                double thisWeek,
                double thisMonth,
                double thisYear
        ) {
            this.today = today;
            this.thisWeek = thisWeek;
            this.thisMonth = thisMonth;
            this.thisYear = thisYear;
        }
    }


    /**
     * Buckets items by date, summing a value per item into each bucket.
     * A bucket is inclusive of every item from its start date through
     * today (matching the original services' exact boundary checks).
     */
    public static <T> BucketTotals bucketByDate(
            List<T> items,
            Function<T, LocalDate> dateExtractor,
            ToDoubleFunction<T> valueExtractor
    ) {

        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.with(DayOfWeek.MONDAY);
        LocalDate startOfMonth = today.withDayOfMonth(1);
        LocalDate startOfYear = today.withDayOfYear(1);

        double todayTotal = 0;
        double weekTotal = 0;
        double monthTotal = 0;
        double yearTotal = 0;

        for (T item : items) {

            LocalDate date = dateExtractor.apply(item);

            if (date == null) {
                continue;
            }

            double value = valueExtractor.applyAsDouble(item);

            if (date.equals(today)) {
                todayTotal += value;
            }

            if (!date.isBefore(startOfWeek) && !date.isAfter(today)) {
                weekTotal += value;
            }

            if (!date.isBefore(startOfMonth) && !date.isAfter(today)) {
                monthTotal += value;
            }

            if (!date.isBefore(startOfYear) && !date.isAfter(today)) {
                yearTotal += value;
            }
        }

        return new BucketTotals(todayTotal, weekTotal, monthTotal, yearTotal);
    }


    /** Convenience overload for pure counting (value = 1 per item). */
    public static <T> BucketTotals countByDate(
            List<T> items,
            Function<T, LocalDate> dateExtractor
    ) {
        return bucketByDate(items, dateExtractor, item -> 1.0);
    }
}
