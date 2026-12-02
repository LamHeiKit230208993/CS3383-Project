# TC-ALERT-005 Configurable price drops

Use isolated H2 and a fixed clock. Save the exact milk pack to Wishlist and
create price-drop rules for HK$3 and 25%. Accept a live snapshot of HK$12
and HK$8 at two retailers, followed by HK$9 and HK$6.

- The threshold includes equality. The percentage rule lists both retailers.
  The amount rule lists only the first. History retains prior and final amounts.
- The unit tests check both sides of the target and amount boundaries. They
  also check a percentage exactly at and just below its threshold, a missing
  baseline, a zero prior price, and blank or invalid condition names. These
  pairs show the decision changing when the current price or prior-price
  condition changes.
- A missing baseline, a sample import, and a zero percentage denominator
  produce no drop event. Reject zero thresholds and percentages above 100.
- Editing a due legacy interval rule evaluates its cached live prices only
  while it is enabled, not waiting for a fresh feed, and still wishlisted.
  Check the qualifying, waiting, paused, and removed Wishlist states.
- Create a percentage rule through Alerts and change it to an amount rule.
  Verify the editor shows the selected kind and defaults new price rules to Daily.
- Prepare a percentage rule through Ask. Verify the confirmation card appears
  before any write and the saved rule uses Daily unless the shopper picks
  a different schedule.
- For a due calendar-and-price rule, a qualifying cached listing leaves the
  rule pending. A later accepted qualifying live snapshot fires it.
- In Chrome, open the editor with the keyboard, create both drop kinds,
  refresh the fixture feed, and verify prior and current retailer amounts.
  Check History at desktop and phone widths in all three languages.

Sources are [WatchPriceKindTest](../../../src/test/java/com/pricewatch/notifications/WatchPriceKindTest.java),
[WatchRuleServiceTest](../../../src/test/java/com/pricewatch/notifications/WatchRuleServiceTest.java),
[AlertCenterControllerTest](../../../src/test/java/com/pricewatch/web/AlertCenterControllerTest.java),
and [AskShoppingToolsTest](../../../src/test/java/com/pricewatch/web/AskShoppingToolsTest.java).
