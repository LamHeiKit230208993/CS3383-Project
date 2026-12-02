package com.pricewatch.catalog;

import com.pricewatch.catalog.persistence.DailyRefreshState;
import com.pricewatch.catalog.repository.DailyRefreshStateRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DailyRefreshCoordinatorTest {
    private static final Instant NOW = Instant.parse("2026-11-26T03:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private final CatalogService catalog = mock(CatalogService.class);
    private final DailyRefreshStateRepository states = mock(DailyRefreshStateRepository.class);

    @Test
    void disabledAutomaticRefreshDoesNotQueueWorkOrShowAFailure() {
        var queued = new AtomicReference<Runnable>();
        var coordinator = new DailyCatalogueRefresh(catalog, states, CLOCK, queued::set, false);
        coordinator.onUse();
        assertNull(queued.get());
        assertFalse(coordinator.failedToday(null));
        verifyNoInteractions(catalog, states);
    }

    @Test
    void queueRejectionAllowsAnotherPageVisitToScheduleTheCheck() {
        var queued = new AtomicReference<Runnable>();
        var coordinator = new DailyCatalogueRefresh(catalog, states, CLOCK, task -> {
            if (queued.getAndSet(task) == null) throw new RejectedExecutionException("Fixture queue busy");
        }, true);
        var accepted = new ImportStatus("SAMPLE", "fixture", NOW, null, "sample", 1, 1, 0);
        when(catalog.status()).thenReturn(accepted);
        coordinator.onUse();
        Runnable rejected = queued.get();
        coordinator.onUse();
        assertNotSame(rejected, queued.get());
        queued.get().run();
        verify(catalog).status();
        assertFalse(coordinator.failedToday(accepted));
    }

    @Test
    void acceptedLiveRefreshStillSucceedsWhenWritingItsAttemptStateFails() {
        var accepted = new ImportStatus("LIVE", "fixture", NOW, null, "current", 1, 1, 0);
        when(catalog.refreshLive()).thenReturn(accepted);
        when(states.saveAndFlush(any(DailyRefreshState.class)))
                .thenThrow(new IllegalStateException("Fixture state write failed"));
        var queued = new AtomicReference<Runnable>();
        var coordinator = new DailyCatalogueRefresh(catalog, states, CLOCK, queued::set, true);
        assertSame(accepted, coordinator.refreshManually());
        assertFalse(coordinator.failedToday(accepted));
        coordinator.onUse();
        assertNull(queued.get());
        verify(catalog).refreshLive();
    }
}
