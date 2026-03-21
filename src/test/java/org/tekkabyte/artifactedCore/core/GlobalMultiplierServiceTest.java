package org.tekkabyte.artifactedCore.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalMultiplierServiceTest {
    private static GlobalMultiplierService inactiveService() {
        return new GlobalMultiplierService(null, 0.0d, 0L);
    }

    private static GlobalMultiplierService activeService(double multiplier) {
        return new GlobalMultiplierService(null, multiplier, System.currentTimeMillis() + 60_000L);
    }

    @Test
    void defaultsToNeutralMultiplierWhenInputIsInvalid() {
        GlobalMultiplierService service = inactiveService();

        assertEquals(1.0d, service.incomeMultiplier());
        assertFalse(service.hasActiveIncomeMultiplier());
    }

    @Test
    void appliesIncomeMultiplierUsingFloorRounding() {
        GlobalMultiplierService service = activeService(1.5d);

        assertEquals(150L, service.applyIncomeMultiplier(100L));
        assertEquals(1L, service.applyIncomeMultiplier(1L));
    }

    @Test
    void deactivateResetsBackToNeutral() {
        GlobalMultiplierService service = activeService(2.0d);

        assertTrue(service.hasActiveIncomeMultiplier());
        service.deactivateIncomeMultiplier();

        assertEquals(1.0d, service.incomeMultiplier());
        assertFalse(service.hasActiveIncomeMultiplier());
        assertEquals(75L, service.applyIncomeMultiplier(75L));
    }

    @Test
    void tryActivateDoesNotOverrideExistingMultiplier() {
        GlobalMultiplierService service = activeService(2.0d);

        assertFalse(service.tryActivateIncomeMultiplier(3.0d, 120_000L));
        assertEquals(2.0d, service.incomeMultiplier());
        assertTrue(service.hasActiveIncomeMultiplier());
    }

    @Test
    void formatsReadableMultiplierLabels() {
        assertEquals("2x", GlobalMultiplierService.formatMultiplier(2.0d));
        assertEquals("1.25x", GlobalMultiplierService.formatMultiplier(1.25d));
    }

    @Test
    void formatsReadableDurations() {
        assertEquals("45s", GlobalMultiplierService.formatDuration(45_000L));
        assertEquals("1h 30m", GlobalMultiplierService.formatDuration(5_400_000L));
        assertEquals("1d 2h", GlobalMultiplierService.formatDuration(93_600_000L));
    }
}
