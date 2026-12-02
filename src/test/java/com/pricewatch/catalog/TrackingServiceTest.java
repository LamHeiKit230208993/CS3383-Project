package com.pricewatch.catalog;

import com.pricewatch.catalog.importer.CatalogJsonParser;
import com.pricewatch.catalog.importer.CatalogReplacementService;
import com.pricewatch.catalog.importer.ConsumerCouncilSourceClient;
import com.pricewatch.catalog.repository.AcceptedImportRepository;
import com.pricewatch.catalog.repository.OfferRepository;
import com.pricewatch.catalog.repository.ProductRepository;
import com.pricewatch.catalog.repository.RetailerListingRepository;
import com.pricewatch.notifications.repository.AlertEventRepository;
import com.pricewatch.notifications.repository.NotificationSettingsRepository;
import com.pricewatch.shopping.repository.ShoppingListItemRepository;
import com.pricewatch.shopping.repository.ShoppingListRepository;
import com.pricewatch.tracking.PriceObservationView;
import com.pricewatch.tracking.PriceHistoryEntry;
import com.pricewatch.tracking.DemoHistoryService;
import com.pricewatch.tracking.TrackingService;
import com.pricewatch.tracking.TrackingView;
import com.pricewatch.tracking.repository.PriceObservationRepository;
import com.pricewatch.tracking.repository.SavedProductRepository;
import com.pricewatch.tracking.repository.TrackingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tracking-j05;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.main.web-application-type=servlet",
        "pricewatch.jobs.enabled=false"
})
@AutoConfigureMockMvc
class TrackingServiceTest {
    private static final java.time.Instant START = java.time.Instant.parse("2026-11-06T04:00:00Z");
    @Autowired private CatalogService catalog;
    @Autowired private TrackingService tracking;
    @Autowired private DemoHistoryService demo;
    @Autowired private TrackingRepository trackingRepository;
    @Autowired private PriceObservationRepository observationRepository;
    @Autowired private SavedProductRepository savedRepository;
    @Autowired private AlertEventRepository alertEventRepository;
    @Autowired private NotificationSettingsRepository notificationSettingsRepository;
    @Autowired private AcceptedImportRepository acceptedImportRepository;
    @Autowired private OfferRepository offerRepository;
    @Autowired private RetailerListingRepository listingRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ShoppingListItemRepository itemRepository;
    @Autowired private ShoppingListRepository listRepository;
    @Autowired private CatalogJsonParser parser;
    @Autowired private CatalogReplacementService replacementService;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private Clock appClock;
    @Autowired private MockMvc mvc;
    private final AtomicReference<java.time.Instant> now = new AtomicReference<>(START);

    @BeforeEach
    void clearDatabase() {
        now.set(START);
        when(appClock.instant()).thenAnswer(invocation -> now.get());
        alertEventRepository.deleteAllInBatch();
        observationRepository.deleteAllInBatch();
        trackingRepository.deleteAllInBatch();
        savedRepository.deleteAllInBatch();
        itemRepository.deleteAllInBatch();
        listRepository.deleteAllInBatch();
        offerRepository.deleteAllInBatch();
        listingRepository.deleteAllInBatch();
        acceptedImportRepository.deleteAllInBatch();
        productRepository.deleteAllInBatch();
        notificationSettingsRepository.deleteAllInBatch();
    }

    @Test
    void productWideTrackingEnrollsNewLiveRetailersAndStopsTogether() throws Exception {
        String first = "{\"supermarketCode\":\"STORE-A\",\"price\":\"10.00\"}";
        String second = "{\"supermarketCode\":\"STORE-B\",\"price\":\"4.00\"}";
        catalog.accept(json(product("TRACK-ALL", "[" + first + "]")), "LIVE", "fixture-live");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/saved/save").param("code", "TRACK-ALL"))
                .andExpect(status().is3xxRedirection());
        long firstId = tracking.trackingPeriods().getFirst().id();
        tracking.configureDrop(firstId, true);
        tracking.startAll("TRACK-ALL");
        assertEquals(1, tracking.trackingPeriods().size());

        byte[] expanded = json(product("TRACK-ALL", "[" + first + "," + second + "]"));
        catalog.accept(expanded, "SAMPLE", "fixture-sample");
        assertEquals(1, tracking.trackingPeriods().size());
        catalog.accept(expanded, "LIVE", "fixture-live");
        catalog.accept(expanded, "LIVE", "fixture-live");
        assertEquals(2, tracking.trackingPeriods().size());
        assertTrue(tracking.trackingPeriods().stream().allMatch(period -> period.observations().size() == 1));
        assertEquals(0, alertEventRepository.count(), "Different retailers cannot form a drop comparison.");
        assertThrows(IllegalArgumentException.class, () -> tracking.stop(firstId));
        mvc.perform(get("/saved")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/saved/remove\"")));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/saved/remove").param("code", "TRACK-ALL"))
                .andExpect(status().is3xxRedirection());
        String third = "{\"supermarketCode\":\"STORE-C\",\"price\":\"3.00\"}";
        catalog.accept(json(product("TRACK-ALL", "[" + first + "," + second + "," + third + "]")),
                "LIVE", "fixture-live");
        assertEquals(2, tracking.trackingPeriods().size());
        assertTrue(tracking.trackingPeriods().stream().noneMatch(TrackingView::enabled));
        assertTrue(tracking.allRetailersProducts().isEmpty());
    }

    @Test
    void wishlistTracksEveryRetailerAndOnlyLiveImportsAddChangedObservations() {
        catalog.accept(json(product("TRACK-1", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"9.00\"}]")), "SAMPLE", "fixture");
        tracking.save("TRACK-1");
        tracking.save("TRACK-1");

        assertEquals(1, tracking.savedProducts().size());
        assertEquals(2, tracking.trackingPeriods().stream().filter(TrackingView::enabled).count());
        assertTrue(tracking.trackingPeriods().stream().allMatch(period -> period.observations().isEmpty()),
                "A sample must not seed live history.");

        catalog.accept(json(product("TRACK-1", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.0000\"},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"9.00\"}]")), "LIVE", "fixture-live");
        assertEquals(2, observationRepository.count());
        assertEquals("fixture-live", observationRepository.findAll().getFirst().getSourceUrl());

        catalog.accept(json(product("TRACK-1", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5\"},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"9.00\"}]")), "LIVE", "fixture-live");
        assertEquals(2, observationRepository.count(), "A consecutive identical price is skipped.");

        catalog.accept(json(product("TRACK-1", "[{\"supermarketCode\":\"STORE-A\",\"price\":null},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"9.00\"}]")), "LIVE", "fixture-live");
        catalog.accept(json(product("TRACK-1", "[{\"supermarketCode\":\"STORE-A\",\"price\":null},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"9.00\"}]")), "LIVE", "fixture-live");
        assertEquals(3, observationRepository.count(), "One null gap is recorded; repeated gaps are skipped.");

        catalog.accept(json(product("TRACK-1", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"4.00\"},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"9.00\"}]")), "LIVE", "fixture-live");
        List<PriceObservationView> history = tracking.trackingPeriods().stream()
                .filter(period -> period.retailerCode().equals("STORE-A")).findFirst().orElseThrow().observations();
        assertEquals(3, history.size());
        assertEquals(new BigDecimal("4.0000"), history.getFirst().price());
        assertNull(history.get(1).price());
        assertEquals(new BigDecimal("5.0000"), history.getLast().price());
    }

    @Test
    void savedPageAndAlertPageRenderWithTheirOwnScenes() throws Exception {
        catalog.importSample();

        mvc.perform(get("/saved").param("code", "P000000124"))
                .andExpect(status().isOk())
                .andExpect(view().name("market-desk"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Save to wishlist")));

        mvc.perform(get("/alerts"))
                .andExpect(status().isOk())
                .andExpect(view().name("market-desk"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Alert history")));
    }

    @Test
    void removingWishlistPausesRulesAndResavingRestoresThemWithANewLiveBaseline() {
        catalog.accept(json(product("TRACK-2", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"10.00\"}]")),
                "SAMPLE", "fixture-sample");
        tracking.save("TRACK-2");
        TrackingView oldPeriod = tracking.start("TRACK-2", "STORE-A");
        tracking.configureDrop(oldPeriod.id(), true);
        tracking.configureTarget(oldPeriod.id(), new BigDecimal("9.00"));

        catalog.accept(json(product("TRACK-2", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"10.00\"}]")),
                "LIVE", "fixture-live");
        assertEquals(1, tracking.trackingPeriods().getFirst().observations().size());
        tracking.removeSaved("TRACK-2");
        assertTrue(tracking.savedProducts().isEmpty());
        assertTrue(tracking.allRetailersProducts().isEmpty());
        now.set(START.plusSeconds(60));
        catalog.accept(json(product("TRACK-2", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"8.00\"}]")),
                "LIVE", "fixture-live");
        assertEquals(1, observationRepository.count());
        assertEquals(0, alertEventRepository.count());

        now.set(START.plusSeconds(120));
        tracking.save("TRACK-2");
        TrackingView newPeriod = tracking.trackingPeriods().getFirst();
        assertNotEquals(oldPeriod.id(), newPeriod.id());
        assertTrue(newPeriod.observations().isEmpty(), "Re-saving must not fill a paused period with observations.");
        assertTrue(newPeriod.dropEnabled());
        assertEquals(new BigDecimal("9.0000"), newPeriod.targetPrice());
        now.set(START.plusSeconds(180));
        catalog.accept(json(product("TRACK-2", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"7.00\"}]")),
                "LIVE", "fixture-live");
        assertEquals(1, alertEventRepository.findAll().stream().filter(event -> "TARGET".equals(event.getType())).count());
        assertEquals(0, alertEventRepository.findAll().stream().filter(event -> "DROP".equals(event.getType())).count());
        now.set(START.plusSeconds(240));
        catalog.accept(json(product("TRACK-2", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"6.00\"}]")),
                "LIVE", "fixture-live");

        assertEquals(1, tracking.trackingPeriods().stream().filter(period -> period.id() == oldPeriod.id())
                .findFirst().orElseThrow().observations().size());
        assertEquals(2, tracking.trackingPeriods().getFirst().observations().size());
        assertEquals(1, alertEventRepository.findAll().stream().filter(event -> "DROP".equals(event.getType())).count());

        tracking.deleteHistory(oldPeriod.id());
        assertTrue(tracking.trackingPeriods().stream().filter(period -> period.id() == oldPeriod.id())
                .findFirst().orElseThrow().observations().isEmpty());
        assertEquals(1, tracking.savedProducts().size(), "Deleting history does not unsave the product.");
    }

    @Test
    void failedEnrolmentRollsBackTheWishlistEntryAndTrackAllFlag() {
        catalog.accept(json(product("TRACK-FAIL", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"10.00\"},"
                + "{\"supermarketCode\":\"STORE-B\",\"price\":\"8.00\"}]")), "LIVE", "fixture-live");
        jdbc.execute("alter table product_tracking_periods add constraint ck_wishlist_enrolment_failure check (retailer_code <> 'STORE-B')");
        try {
            assertThrows(DataIntegrityViolationException.class, () -> tracking.save("TRACK-FAIL"));
            assertTrue(tracking.savedProducts().isEmpty());
            assertTrue(tracking.allRetailersProducts().isEmpty());
            assertTrue(tracking.trackingPeriods().isEmpty());
            assertEquals(0, observationRepository.count());
        } finally {
            jdbc.execute("alter table product_tracking_periods drop constraint ck_wishlist_enrolment_failure");
        }
    }

    @Test
    void concurrentStartRequestsCreateOnlyOneActivePeriod() throws Exception {
        catalog.accept(json(product("TRACK-3", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"3.00\"}]")),
                "SAMPLE", "fixture");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<TrackingView> first = executor.submit(() -> startTogether(ready, start));
            Future<TrackingView> second = executor.submit(() -> startTogether(ready, start));
            assertTrue(ready.await(5, java.util.concurrent.TimeUnit.SECONDS));
            start.countDown();
            assertEquals(first.get(10, java.util.concurrent.TimeUnit.SECONDS).id(),
                    second.get(10, java.util.concurrent.TimeUnit.SECONDS).id());
            assertEquals(1, trackingRepository.findAllByEnabledTrueOrderByStartedAtDescIdDesc().size());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS));
        }
    }

    @Test
    void failedImportRollsBackItsObservationAndAlertAfterTheyWereWritten() {
        catalog.accept(json(product("TRACK-4", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"10.00\"}]")),
                "SAMPLE", "fixture");
        TrackingView period = tracking.start("TRACK-4", "STORE-A");
        catalog.accept(json(product("TRACK-4", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"10.00\"}]")),
                "LIVE", "fixture-live");
        tracking.configureDrop(period.id(), true);
        var priorStatus = catalog.status();
        long priorObservations = observationRepository.count();
        long priorAlerts = alertEventRepository.count();
        var replacement = parser.parse(json(product("TRACK-4", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"9.00\"}]")));
        jdbc.execute("alter table accepted_import add constraint ck_tracking_import_failure check (checksum <> 'FORCE-ROLLBACK')");
        try {
            assertThrows(DataIntegrityViolationException.class,
                    () -> replacementService.replace(replacement, "LIVE", "fixture-live", appClock.instant(),
                            "FORCE-ROLLBACK"));
            assertEquals(priorStatus, catalog.status());
            assertEquals(priorObservations, observationRepository.count());
            assertEquals(priorAlerts, alertEventRepository.count());
            assertEquals(new BigDecimal("10.0000"), catalog.find("TRACK-4").listings().getFirst().price());
        } finally {
            jdbc.execute("alter table accepted_import drop constraint ck_tracking_import_failure");
        }
    }

    @Test
    void openingHistoryPurgesObservationsOlderThanNinetyDays() {
        catalog.accept(json(product("TRACK-5", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"}]")),
                "SAMPLE", "fixture");
        TrackingView period = tracking.start("TRACK-5", "STORE-A");
        observationRepository.save(new com.pricewatch.tracking.persistence.PriceObservationEntity(
                trackingRepository.findById(period.id()).orElseThrow(), new BigDecimal("5.0000"),
                appClock.instant().minusSeconds(91L * 24 * 60 * 60), "fixture", "fixture-checksum"));

        assertTrue(tracking.trackingPeriods().getFirst().observations().isEmpty());
    }

    @Test
    void productHistoryShowsRetainedPricesAndUnknownGapsWithoutChangingRecords() throws Exception {
        String priced = "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"}]";
        String gap = "[{\"supermarketCode\":\"STORE-A\",\"price\":null}]";
        catalog.accept(json(product("TRACK-TABLE", priced)), "LIVE", "fixture-live");
        TrackingView period = tracking.start("TRACK-TABLE", "STORE-A");
        now.set(START.plusSeconds(3600));
        catalog.accept(json(product("TRACK-TABLE", gap)), "LIVE", "fixture-live");
        observationRepository.save(new com.pricewatch.tracking.persistence.PriceObservationEntity(
                trackingRepository.findById(period.id()).orElseThrow(), new BigDecimal("1.0000"),
                START.minusSeconds(91L * 24 * 60 * 60), "fixture", "fixture-checksum"));

        var rows = tracking.priceHistory("TRACK-TABLE");
        assertEquals(2, rows.size());
        assertEquals(now.get(), rows.getFirst().retrievedAt());
        assertEquals("STORE-A", rows.getFirst().retailerCode());
        assertNull(rows.getFirst().price());
        assertEquals(new BigDecimal("5.0000"), rows.getLast().price());
        mvc.perform(get("/products/TRACK-TABLE/history")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Unknown")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("HK$5.00")));
        assertEquals(3, observationRepository.count());

        catalog.accept(json(product("UNTRACKED-PACK", priced)), "SAMPLE", "fixture");
        mvc.perform(get("/products/UNTRACKED-PACK/history")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("No saved price observations")));
    }

    @Test
    void unchangedImportAfterRetentionDoesNotCreateHistoryAndChangedPriceStartsNewBaseline() {
        catalog.accept(json(product("TRACK-6", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"}]")),
                "LIVE", "fixture-live");
        TrackingView period = tracking.start("TRACK-6", "STORE-A");
        tracking.configureDrop(period.id(), true);
        assertEquals(1, observationRepository.count());

        now.set(START.plusSeconds(91L * 24 * 60 * 60));
        catalog.accept(json(product("TRACK-6", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"}]")),
                "LIVE", "fixture-live");
        assertEquals(0, observationRepository.count(), "An unchanged current price does not repopulate expired history.");

        now.set(now.get().plusSeconds(1));
        catalog.accept(json(product("TRACK-6", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"4.00\"}]")),
                "LIVE", "fixture-live");
        assertEquals(1, observationRepository.count());
        assertEquals(0, alertEventRepository.findAll().stream().filter(event -> "DROP".equals(event.getType())).count(),
                "A post-retention price starts a new baseline; there is no retained adjacent price to compare.");
    }

    @Test
    void targetDoesNotUseSampleOrExpiredHistory() {
        catalog.accept(json(product("TRACK-7", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"}]")),
                "LIVE", "fixture-live");
        TrackingView period = tracking.start("TRACK-7", "STORE-A");
        assertEquals(1, observationRepository.count());

        catalog.accept(json(product("TRACK-7", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"1.00\"}]")),
                "SAMPLE", "fixture-sample");
        tracking.configureTarget(period.id(), new BigDecimal("6.00"));
        assertEquals(0, alertEventRepository.findAll().stream().filter(event -> "TARGET".equals(event.getType())).count(),
                "A sample replacement must not make a previous live observation current.");

        var oldLiveImport = parser.parse(json(product("TRACK-7", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"4.00\"}]")));
        var expiredAt = now.get().minusSeconds(91L * 24 * 60 * 60);
        replacementService.replace(oldLiveImport, "LIVE", "fixture-live", expiredAt, "expired-live");
        assertEquals(1, observationRepository.count(), "A stale changed feed is not recorded as a new observation.");
        tracking.configureTarget(period.id(), new BigDecimal("7.00"));
        assertEquals(0, alertEventRepository.findAll().stream().filter(event -> "TARGET".equals(event.getType())).count(),
                "A target cannot use an accepted LIVE catalogue older than the retention window.");
    }

    @Test
    void wishlistLookupAndBatchAddRespectExistingSelections() throws Exception {
        catalog.importSample();
        mvc.perform(get("/saved").param("code", " "))
                .andExpect(model().attributeDoesNotExist("productToSave", "productLookupError"));
        mvc.perform(get("/saved").param("code", "MISSING"))
                .andExpect(model().attributeExists("productLookupError"));
        mvc.perform(get("/saved").param("code", "P000000124"))
                .andExpect(model().attributeExists("productToSave"));
        mvc.perform(post("/saved/cart")).andExpect(redirectedUrl("/saved"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/saved/save").param("code", "MISSING"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/saved/save").param("code", "P000000124"))
                .andExpect(flash().attributeExists("notice"));
        mvc.perform(get("/saved").param("code", "P000000124"))
                .andExpect(model().attributeDoesNotExist("productToSave", "productLookupError"));
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/saved/cart").param("codes", "P000000124", "MISSING"))
                    .andExpect(redirectedUrl("/saved")).andExpect(flash().attributeExists("notice"));
            assertEquals(1, itemRepository.count());
        }
        mvc.perform(post("/saved/remove").param("code", "P000000124"))
                .andExpect(redirectedUrl("/saved")).andExpect(flash().attributeExists("notice"));
        assertTrue(tracking.savedProducts().isEmpty());
        assertEquals(1, itemRepository.count());
    }

    @Test
    void trackingRoutesStartAndStopRealPeriodsAndRejectMissingInputs() throws Exception {
        catalog.importSample();
        mvc.perform(post("/tracking/start").param("code", "P000000124").param("retailerCode", "MISSING"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/tracking/start-all").param("code", "MISSING"))
                .andExpect(flash().attributeExists("error"));
        assertTrue(tracking.trackingPeriods().isEmpty());
        mvc.perform(post("/tracking/start").param("code", "P000000124").param("retailerCode", "AEON"))
                .andExpect(flash().attributeExists("notice"));
        String id = Long.toString(tracking.trackingPeriods().getFirst().id());
        mvc.perform(post("/tracking/history/delete").param("trackingId", "-1"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/tracking/stop").param("trackingId", "invalid"))
                .andExpect(status().isBadRequest()).andExpect(view().name("market-desk"));
        mvc.perform(post("/tracking/stop").param("trackingId", "-1"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/tracking/stop").param("trackingId", id))
                .andExpect(flash().attributeExists("notice"));
        assertFalse(tracking.trackingPeriods().getFirst().enabled());
        mvc.perform(post("/tracking/history/delete").param("trackingId", id))
                .andExpect(flash().attributeExists("notice"));
        mvc.perform(post("/tracking/start-all").param("code", "P000000124"))
                .andExpect(flash().attributeExists("notice"));
        assertEquals(4, tracking.trackingPeriods().stream().filter(TrackingView::enabled).count());
        mvc.perform(post("/tracking/stop-all").param("code", "P000000124"))
                .andExpect(flash().attributeExists("notice"));
        assertTrue(tracking.trackingPeriods().stream().noneMatch(TrackingView::enabled));
    }

    @Test
    void legacyAlertRoutesRetainRetailerSettingsAndUpdateExistingEvents() throws Exception {
        catalog.accept(json(product("TRACK-ALERT", "[{\"supermarketCode\":\"STORE-A\",\"price\":\"5.00\"}]")),
                "LIVE", "fixture-live");
        String id = Long.toString(tracking.start("TRACK-ALERT", "STORE-A").id());
        mvc.perform(post("/alerts/target").param("trackingId", id).param("targetPrice", "6.00")
                        .param("code", "TRACK-ALERT"))
                .andExpect(redirectedUrl("/alerts/rules?code=TRACK-ALERT"))
                .andExpect(flash().attributeExists("notice"));
        assertEquals(0, new BigDecimal("6.00").compareTo(tracking.trackingPeriods().getFirst().targetPrice()));
        mvc.perform(post("/alerts/drop").param("trackingId", id).param("enabled", "true"))
                .andExpect(redirectedUrl("/alerts")).andExpect(flash().attributeExists("notice"));
        assertTrue(tracking.trackingPeriods().getFirst().dropEnabled());
        mvc.perform(post("/alerts/drop").param("trackingId", id))
                .andExpect(flash().attributeExists("notice"));
        assertFalse(tracking.trackingPeriods().getFirst().dropEnabled());
        mvc.perform(post("/alerts/target").param("trackingId", id))
                .andExpect(flash().attributeExists("notice"));
        assertNull(tracking.trackingPeriods().getFirst().targetPrice());
        mvc.perform(post("/alerts/target").param("trackingId", "-1"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/alerts/drop").param("trackingId", "-1"))
                .andExpect(flash().attributeExists("error"));
        long eventId = alertEventRepository.findAll().getFirst().getId();
        mvc.perform(post("/alerts/events/{eventId}/snooze", eventId))
                .andExpect(flash().attributeExists("notice"));
        assertTrue(alertEventRepository.findById(eventId).orElseThrow().getSnoozedUntil().isAfter(now.get()));
        mvc.perform(post("/alerts/events/{eventId}/read", eventId))
                .andExpect(flash().attributeExists("notice"));
        assertEquals(now.get(), alertEventRepository.findById(eventId).orElseThrow().getReadAt());
        mvc.perform(post("/alerts/events/{eventId}/snooze", -1))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/alerts/events/{eventId}/read", -1))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/alerts/settings")).andExpect(redirectedUrl("/alerts"));
    }

    @Test
    void rejectsMissingInactiveProductsAndInvalidRetailersWithoutCreatingPeriods() {
        catalog.importSample();
        assertThrows(IllegalArgumentException.class, () -> tracking.start(null, "AEON"));
        assertThrows(IllegalArgumentException.class, () -> tracking.start(" ", "AEON"));
        assertThrows(IllegalArgumentException.class, () -> tracking.start("MISSING", "AEON"));
        assertThrows(IllegalArgumentException.class, () -> tracking.start("P000000124", null));
        assertThrows(IllegalArgumentException.class, () -> tracking.start("P000000124", " "));
        assertThrows(IllegalArgumentException.class, () -> tracking.start("P000000124", "MISSING"));

        catalog.accept(json(product("REPLACEMENT", "[]")), "SAMPLE", "fixture");
        assertThrows(IllegalArgumentException.class, () -> tracking.startAll("P000000124"));
        assertTrue(tracking.trackingPeriods().isEmpty());
    }

    @Test
    void stopsRetailerPeriodsAndRejectsFurtherRuleEdits() {
        catalog.importSample();
        var period = tracking.start("P000000124", "AEON");
        tracking.configureDrop(period.id(), true);
        assertEquals(List.of(period.id()), tracking.activeLegacyRules().stream().map(TrackingView::id).toList());
        assertThrows(IllegalArgumentException.class, () -> tracking.setLegacyAlertsEnabled("P000000229", period.id(), false));
        tracking.setLegacyAlertsEnabled("P000000124", period.id(), false);
        assertFalse(tracking.activeLegacyRules().getFirst().alertsEnabled());
        tracking.deleteLegacyAlerts("P000000124", period.id());
        assertTrue(tracking.activeLegacyRules().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> tracking.deleteLegacyAlerts("P000000124", period.id()));

        tracking.stop(period.id());
        now.set(START.plusSeconds(1));
        tracking.stop(period.id());
        var stopped = tracking.trackingPeriods().getFirst();
        assertFalse(stopped.enabled());
        assertEquals(START, stopped.stoppedAt());
        assertThrows(IllegalArgumentException.class, () -> tracking.configureDrop(period.id(), true));
        assertThrows(IllegalArgumentException.class, () -> tracking.stop(-1));
        assertThrows(IllegalArgumentException.class, () -> tracking.deleteHistory(-1));
        assertThrows(IllegalArgumentException.class, () -> tracking.configureTarget(-1, BigDecimal.ONE));
    }

    @Test
    void stopsEveryRetailerPeriodWithoutRemovingTheWishlistEntry() {
        catalog.importSample();
        tracking.save("P000000124");
        assertEquals(4, tracking.trackingPeriods().size());

        tracking.stopAll("P000000124");

        assertTrue(tracking.allRetailersProducts().isEmpty());
        assertTrue(savedRepository.existsById("P000000124"));
        assertTrue(tracking.trackingPeriods().stream().allMatch(period -> !period.enabled()
                && START.equals(period.stoppedAt())));
    }

    @Test
    void validatesTargetBoundsAndAcceptsChangesWithoutAlertingWhenTheListingIsUnknown() {
        catalog.accept(json(product("UNKNOWN", "[{\"supermarketCode\":\"STORE-A\",\"price\":null}]")),
                "LIVE", "fixture-live");
        var period = tracking.start("UNKNOWN", "STORE-A");
        assertThrows(IllegalArgumentException.class, () -> tracking.configureTarget(period.id(), new BigDecimal("-0.0001")));
        assertThrows(IllegalArgumentException.class, () -> tracking.configureTarget(period.id(), new BigDecimal("0.00001")));
        assertThrows(IllegalArgumentException.class, () -> tracking.configureTarget(period.id(), new BigDecimal("1000000000000000")));
        assertNull(tracking.trackingPeriods().getFirst().targetPrice());

        var max = new BigDecimal("999999999999999.9999");
        tracking.configureTarget(period.id(), max);
        assertEquals(max, tracking.trackingPeriods().getFirst().targetPrice());
        assertEquals(0, alertEventRepository.count());
        tracking.configureTarget(period.id(), null);
        assertNull(tracking.trackingPeriods().getFirst().targetPrice());
    }

    @Test
    void demoHistoryUsesSyntheticDatesAndSourcesAndReusesExistingTrackingPeriods() {
        assertEquals(new DemoHistoryService.DemoResult(3, 40), demo.seed());
        assertEquals("DEMO", catalog.status().origin());
        assertEquals(5, tracking.trackingPeriods().size());
        assertEquals(3, tracking.allRetailersProducts().size());
        assertEquals(40, observationRepository.count());
        assertEquals(2, alertEventRepository.count());
        var milk = tracking.priceHistory("DEMO-MILK").stream()
                .filter(entry -> "AEON".equals(entry.retailerCode()))
                .sorted(Comparator.comparing(PriceHistoryEntry::retrievedAt))
                .toList();
        assertEquals(List.of(21, 20, 18, 15, 14, 8, 7, 1).stream()
                .map(days -> START.minus(Duration.ofDays(days))).toList(),
                milk.stream().map(PriceHistoryEntry::retrievedAt).toList());
        assertEquals(new BigDecimal("10.0000"), milk.getFirst().price());
        assertEquals(new BigDecimal("8.9000"), milk.getLast().price());
        var milkPeriod = trackingRepository.findById(milk.getLast().trackingId()).orElseThrow();
        assertEquals(milk.getLast().retrievedAt(), milkPeriod.getLastObservedAt());
        assertEquals(milk.getLast().price(), milkPeriod.getLastObservedPrice());
        var coffee = tracking.priceHistory("DEMO-COFFEE");
        assertEquals(16, coffee.size());
        assertTrue(coffee.stream().allMatch(entry -> DemoHistoryService.DEMO_SOURCE.equals(entry.sourceUrl())));
        assertTrue(coffee.stream().anyMatch(entry -> entry.price() == null && "WELLCOME".equals(entry.retailerCode())));
        var originalIds = tracking.trackingPeriods().stream().map(TrackingView::id).sorted().toList();

        now.set(START.plusSeconds(3600));
        assertEquals(new DemoHistoryService.DemoResult(3, 40), demo.seed());
        assertEquals(40, observationRepository.count());
        assertEquals(2, alertEventRepository.count());
        assertEquals(coffee, tracking.priceHistory("DEMO-COFFEE"));
        assertEquals(originalIds, tracking.trackingPeriods().stream().map(TrackingView::id).sorted().toList());
        assertEquals(3, tracking.savedProducts().size());
    }

    private TrackingView startTogether(CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, java.util.concurrent.TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting to start concurrent tracking requests.");
        }
        return tracking.start("TRACK-3", "STORE-A");
    }

    private static byte[] json(String product) {
        return ("[" + product + "]").getBytes(StandardCharsets.UTF_8);
    }

    private static String product(String code, String prices) {
        return """
                {"code":"%s","brand":{"en":"Brand","zh-Hant":"品牌","zh-Hans":"品牌"},
                "name":{"en":"%s","zh-Hant":"商品","zh-Hans":"商品"},
                "cat1Name":{"en":"Food","zh-Hant":"食品","zh-Hans":"食品"},
                "cat2Name":{"en":"Noodles","zh-Hant":"麵","zh-Hans":"面"},
                "cat3Name":{"en":"Instant noodles","zh-Hant":"即食麵","zh-Hans":"即食面"},
                "prices":%s,"offers":[]}
                """.formatted(code, code, prices).trim();
    }
}
