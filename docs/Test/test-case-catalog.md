# Test Case Catalog

[TC-JAVA-COVERAGE-001](cases/TC-JAVA-COVERAGE-001.md) links the mixed JUnit and H2 integration cases used for the Java coverage target.

[TC-CHAT-002](cases/TC-CHAT-002.md) covers shopping confirmations, retries, and conversation return links.
[TC-CHAT-003](cases/TC-CHAT-003.md) covers shopping tool validation, stale previews, Wishlist and alert changes, card context, draft switching, and decimal arithmetic.

[TC-CHAT-001](cases/TC-CHAT-001.md) covers DeepSeek conversation and tool calls,
checked prices, pack choices and follow-ups, chat history, and send and reply recovery.

[TC-SHARE-001](cases/TC-SHARE-001.md) checks list management, scoped budget estimates, JSON round trips, rejected uploads, and isolation of imported copies.
[TC-OFFLINE-001](cases/TC-OFFLINE-001.md) checks a downloaded Cart, catalogue source labels, local edits, and budget calculations with the app stopped.
[TC-DISPLAY-001](cases/TC-DISPLAY-001.md) checks Settings navigation, localized names, high-contrast styling and corner shapes, and keyboard use.
[TC-USABILITY-001](cases/TC-USABILITY-001.md) records a Cart and Settings walkthrough at desktop and phone widths, including the mobile Done control retest.
[TC-ACCEPTANCE-001](cases/TC-ACCEPTANCE-001.md) defines five shopper tasks and the criteria for independent human sign-off.
[TC-HISTORY-001](cases/TC-HISTORY-001.md) checks exact-pack charts, date and retailer filters, interactive observation selection, recorded gaps, and retention.
[TC-PERSONAL-001](cases/TC-PERSONAL-001.md) checks export, reset with and without an Ask session, rollback, and catalogue preservation.
[TC-DATA-005](cases/TC-DATA-005.md) checks demo products in Wishlist, chronological price history, latest state, repeat loads without duplicate records, confirmation, and recorded price gaps.
[TC-DATA-006](cases/TC-DATA-006.md) checks automatic refresh in Hong Kong, queue and state-write failures, recovery, and catalogue protection.
[TC-PACKAGE-001](cases/TC-PACKAGE-001.md) checks ZIP extraction, bundled-runtime startup, HTTP readiness, and the local API-key configuration file.

This index describes maintained checks. Use the [test strategy](strategy.md)
for methods and planned coverage. Detailed steps and limits belong in
`cases/`. Dated results belong in [test history](history.md).

## Latest recorded validation

The 26 November 2026 [four level test review](history.md#four-level-test-review--26-november-2026)
passed **370 Java tests** with **97.25% line** and **87.35% branch** coverage.
The packaged app passed **23 shopper and 15 milestone Chrome scenarios** and
both file database restart and upgrade checks. Human acceptance is pending.

## J01–J04 baseline scenarios

| ID | Area | Expected result | Source |
|---|---|---|---|
| [TC-WEB-001](cases/TC-WEB-001.md) | Real pages and forms | Empty state, sample import, multilingual search, new-query/blank-query mode reset, list edits, validation, escaping, and planned screens use real services | `HelloControllerTest` |
| [TC-DATA-001](cases/TC-DATA-001.md) | File storage | Products, quantity, and checked state survive database reopen | `CatalogPersistenceTest` |
| [TC-DATA-002](cases/TC-DATA-002.md) | Source parser | Checked sample labels/offers survive; numeric decimals retain exact precision; unknown price remains null; invalid records are rejected | `CatalogJsonParserTest` |
| [TC-DATA-003](cases/TC-DATA-003.md) | HTTP source client | Successful bytes are returned; failed HTTP status and oversized responses are rejected | `ConsumerCouncilSourceClientTest` |
| [TC-CATALOG-001](cases/TC-CATALOG-001.md) | Import and comparison | Repeated import has no duplicates; three source names find one code; packs stay separate; ties and missing prices are correct; database-write failure rolls back catalogue, metadata, and list | `CatalogServiceIntegrationTest` |
| [TC-LIST-001](cases/TC-LIST-001.md) | Shopping rules and layout | Saved quantities and prices, Done-row write protection, incomplete totals, and a sticky desktop summary | `ShoppingServiceTest`, `HelloControllerTest`, Chrome shopper suite |
| [TC-SEARCH-001](cases/TC-SEARCH-001.md) | Search relevance | Ranked Matches/Related, multilingual normalization, and exact source-category filtering | `SearchRelevanceTest` |
| [TC-STRUCTURE-001](cases/TC-STRUCTURE-001.md) | Read/query contract | One Cart read supplies rows, preview totals and budget; products, listings, and offers are fetched together | `ShoppingServiceTest`, `HelloControllerModelTest` |
| [TC-BROWSER-001](cases/TC-BROWSER-001.md) | Browser regression | Native forms, compact Cart edits and done state, Discover search return, responsive navigation, and exact estimates | `market-desk.cjs` |

Case descriptions state expected behaviour; they do not prove a later build passed.

## J05–J08 milestone checks

| ID | Area | Expected result | Source |
|---|---|---|---|
| [TC-TRACK-001](cases/TC-TRACK-001.md) | Wishlist and tracking | Product-wide enrollment, retention, rollback, file reopen, and wishlist, tracking, and legacy alert forms with real H2 state | `TrackingServiceTest`, `TrackingPersistenceRestartTest` |
| [TC-ALERT-001](cases/TC-ALERT-001.md) | Retailer price alerts | Targets, drop evidence, snooze, persisted alert switches, and tracking after rule deletion | `AlertServiceTest`, `TrackingPersistenceRestartTest` |
| [TC-ALERT-002](cases/TC-ALERT-002.md) | Product-wide targets | Qualifying retailers, repeat prevention, rearm, persisted switches, history grouping, and import rollback | `ProductTargetServiceTest`, `AlertTimelineTest`, `TrackingPersistenceRestartTest` |
| [TC-ALERT-003](cases/TC-ALERT-003.md) | Independent and combined Watch rules | Separate thresholds, pending cadence, grouped evidence, concurrent checks, import rollback, and H2 upgrade | `WatchRuleServiceTest` |
| [TC-ALERT-004](cases/TC-ALERT-004.md) | Scheduled and repeating alerts | One-time completion, price repeat limits, Hong Kong calendar repeats, pause, pending rules, and previous H2 constraints | `WatchRuleServiceTest` |
| [TC-BUDGET-001](cases/TC-BUDGET-001.md) | Planned budget | Settings card, selected-retailer totals, Discover and Cart progress, validation, and H2 file reopen | `BudgetServiceTest`, `BudgetPageTest`, `BudgetSettingsPersistenceTest` |
| [TC-REMINDER-001](cases/TC-REMINDER-001.md) | Time alerts | H2 migration and rollback, active and orphan history, snooze, dismissal, stale actions, and migrated Cart defaults | `LegacyReminderMigrationTest`, `SecondaryDisplayTest` |
| [TC-ALERT-005](cases/TC-ALERT-005.md) | Price drops | HKD and percentage thresholds, comparison boundaries, matched retailers, saved evidence, Daily default, and Ask confirmation | `WatchPriceKindTest`, `WatchRuleServiceTest`, `AlertCenterControllerTest`, `AskShoppingToolsTest`, Chrome milestone suite |
| [TC-ALERT-006](cases/TC-ALERT-006.md) | In-app pop-ups | Fresh price and reminder events, dismissal, phone placement, and History link | `AlertCenterControllerTest`, Chrome milestone suite |
| [TC-MILESTONE-001](cases/TC-MILESTONE-001.md) | Combined browser flow | Wishlist tracking, shared alert editor and history, one-time and calendar rules, legacy rules, budget, and responsive pages | `milestone-check.cjs` |
| [TC-UPGRADE-001](cases/TC-UPGRADE-001.md) | Existing database upgrade | An old baseline's catalogue, selected retailer, quantity and checked state survive the new schema | `persistence-check.cjs` with `BASELINE_JAR` |

The retired prototype cases and their original source links are preserved in
[history](history.md#tc-web-002--retired-prototype-scenes-and-assets).
