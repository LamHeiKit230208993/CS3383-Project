package com.pricewatch.notifications;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WatchPriceKindTest {
    @Test
    void targetAndDropKindsCompareBothSidesOfTheirThreshold() {
        assertTrue(WatchPriceKind.TARGET.matches(new BigDecimal("5"), new BigDecimal("5"), null));
        assertFalse(WatchPriceKind.TARGET.matches(new BigDecimal("5"), new BigDecimal("5.01"), null));
        assertFalse(WatchPriceKind.DROP_AMOUNT.matches(new BigDecimal("3"), new BigDecimal("7"), null));
        assertTrue(WatchPriceKind.DROP_AMOUNT.matches(new BigDecimal("3"), new BigDecimal("7"), new BigDecimal("10")));
        assertFalse(WatchPriceKind.DROP_AMOUNT.matches(new BigDecimal("3"), new BigDecimal("7.01"), new BigDecimal("10")));
    }

    @Test
    void percentageDropRequiresPositiveBaselineAndIncludesEquality() {
        assertFalse(WatchPriceKind.DROP_PERCENT.matches(new BigDecimal("25"), new BigDecimal("0"), null));
        assertFalse(WatchPriceKind.DROP_PERCENT.matches(new BigDecimal("25"), new BigDecimal("0"), BigDecimal.ZERO));
        assertTrue(WatchPriceKind.DROP_PERCENT.matches(new BigDecimal("25"), new BigDecimal("75"), new BigDecimal("100")));
        assertFalse(WatchPriceKind.DROP_PERCENT.matches(new BigDecimal("25"), new BigDecimal("75.01"), new BigDecimal("100")));
    }

    @Test
    void parsingAndValidationKeepDefaultsAndRejectInvalidDropThresholds() {
        assertEquals(WatchPriceKind.TARGET, WatchPriceKind.parse(null));
        assertEquals(WatchPriceKind.TARGET, WatchPriceKind.parse("  "));
        assertEquals(WatchPriceKind.DROP_AMOUNT, WatchPriceKind.parse("DROP_AMOUNT"));
        assertEquals(new BigDecimal("0.0000"), WatchPriceKind.TARGET.validate(BigDecimal.ZERO));
        assertEquals(new BigDecimal("100.0000"), WatchPriceKind.DROP_PERCENT.validate(new BigDecimal("100")));
        assertThrows(IllegalArgumentException.class, () -> WatchPriceKind.parse("drop_percent"));
        assertThrows(IllegalArgumentException.class, () -> WatchPriceKind.DROP_AMOUNT.validate(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> WatchPriceKind.DROP_PERCENT.validate(new BigDecimal("100.01")));
    }
}
