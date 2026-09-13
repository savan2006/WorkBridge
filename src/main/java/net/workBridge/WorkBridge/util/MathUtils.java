package net.workBridge.WorkBridge.util;

/*
 * Shared helpers for the analytics layer. Every service under
 * service/analytics/ independently reimplemented the same
 * round-to-2-decimals expression (Math.round(value * 100.0) / 100.0)
 * — 30 occurrences across 19 files, byte-for-byte identical. Pulling
 * it here means there is exactly one place that defines "2 decimal
 * places" for a percentage or currency figure, instead of 19 places
 * that all have to agree by coincidence.
 *
 * This class is intentionally tiny — it holds only what was
 * genuinely duplicated, not a general-purpose math grab-bag.
 */
public final class MathUtils {

    private MathUtils() {
        // Static utility class — never instantiated.
    }


    // ====================================================
    // ROUND TO 2 DECIMAL PLACES
    // ====================================================

    /*
     * Used throughout the analytics layer for percentages, average
     * ratings, and currency figures. Returns 0.0 for a null input
     * rather than throwing, matching how every call site already
     * guarded against null before calling Math.round() directly.
     */
    public static double round2(Double value) {

        if (value == null) {

            return 0.0;
        }


        return Math.round(
                value * 100.0
        ) / 100.0;
    }


    public static double round2(double value) {

        return Math.round(
                value * 100.0
        ) / 100.0;
    }


    // ====================================================
    // SAFE PERCENTAGE
    // ====================================================

    /*
     * (numerator / denominator) * 100, rounded to 2 decimal places,
     * returning 0.0 instead of NaN/Infinity when denominator is 0.
     * The same zero-guard-then-divide shape appeared independently
     * in every analytics service that computes a rate (acceptance
     * rate, completion rate, cancellation rate, etc.).
     */
    public static double safePercentage(
            long numerator,
            long denominator
    ) {

        if (denominator == 0) {

            return 0.0;
        }


        return round2(
                (numerator * 100.0) / denominator
        );
    }


    public static double safePercentage(
            double numerator,
            double denominator
    ) {

        if (denominator == 0) {

            return 0.0;
        }


        return round2(
                (numerator * 100.0) / denominator
        );
    }
}
