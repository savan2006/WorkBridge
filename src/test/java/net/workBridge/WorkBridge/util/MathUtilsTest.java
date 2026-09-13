package net.workBridge.WorkBridge.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 * MathUtils replaced 34 independent copies of the same rounding
 * expression across the codebase (see the class-level comment on
 * MathUtils for the full count). A single well-tested definition
 * here now backs every one of those call sites, instead of 25 files
 * that each had to get the same three lines right on their own.
 */
class MathUtilsTest {

    // ====================================================
    // round2
    // ====================================================

    @Test
    void round2ShouldRoundToTwoDecimalPlaces() {

        assertEquals(
                123.46,
                MathUtils.round2(123.4567)
        );

        assertEquals(
                123.45,
                MathUtils.round2(123.4549)
        );
    }


    @Test
    void round2ShouldHandleWholeNumbers() {

        assertEquals(
                100.0,
                MathUtils.round2(100.0)
        );
    }


    @Test
    void round2ShouldHandleZero() {

        assertEquals(
                0.0,
                MathUtils.round2(0.0)
        );
    }


    @Test
    void round2ShouldHandleNegativeValues() {

        assertEquals(
                -45.68,
                MathUtils.round2(-45.6789)
        );
    }


    @Test
    void round2BoxedShouldReturnZeroForNull() {

        assertEquals(
                0.0,
                MathUtils.round2((Double) null)
        );
    }


    @Test
    void round2BoxedShouldMatchPrimitiveForSameValue() {

        assertEquals(
                MathUtils.round2(55.555),
                MathUtils.round2(Double.valueOf(55.555))
        );
    }


    // ====================================================
    // safePercentage (long overload)
    // ====================================================

    @Test
    void safePercentageShouldComputeCorrectPercentage() {

        assertEquals(
                50.0,
                MathUtils.safePercentage(5L, 10L)
        );

        assertEquals(
                33.33,
                MathUtils.safePercentage(1L, 3L)
        );
    }


    @Test
    void safePercentageShouldReturnZeroWhenDenominatorIsZero() {

        assertEquals(
                0.0,
                MathUtils.safePercentage(5L, 0L)
        );
    }


    @Test
    void safePercentageShouldReturnZeroWhenNumeratorIsZero() {

        assertEquals(
                0.0,
                MathUtils.safePercentage(0L, 10L)
        );
    }


    @Test
    void safePercentageShouldHandleFullCompletion() {

        assertEquals(
                100.0,
                MathUtils.safePercentage(10L, 10L)
        );
    }


    // ====================================================
    // safePercentage (double overload)
    // ====================================================

    @Test
    void safePercentageDoubleShouldComputeCorrectPercentage() {

        assertEquals(
                25.0,
                MathUtils.safePercentage(25.0, 100.0)
        );
    }


    @Test
    void safePercentageDoubleShouldReturnZeroWhenDenominatorIsZero() {

        assertEquals(
                0.0,
                MathUtils.safePercentage(25.0, 0.0)
        );
    }
}
