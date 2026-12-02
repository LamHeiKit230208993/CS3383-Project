# TC-CHAT-003 · Ask shopping tools

Use the exact-pack and named-list fixtures in
[AskShoppingToolsTest](../../../src/test/java/com/pricewatch/web/AskShoppingToolsTest.java).
The test doubles cover tool validation, proposed writes, and provider context.
Browser and request workflow behavior are covered by
[TC-CHAT-002](TC-CHAT-002.md).

1. Prepare the same named-list add twice in one turn. Apply the resulting
   operation once. Expect one request to add the requested number of packs to
   that list and keep its retailer.
2. Prepare a one-pack removal. Change the row quantity before applying.
   Expect a fresh preview. Applying that preview reduces the quantity by one
   and keeps the selected retailer.
3. Prepare a combined price and calendar rule over two turns. Check that the
   draft identifies missing fields and the complete preview shows Hong Kong
   time. Expect no saved rule before applying the proposal.
4. Read a named list with one unknown price in Traditional Chinese. Expect the
   known subtotal, incomplete estimate, saved limit, and an unknown-price label.
5. Calculate grouped amounts and a percentage. Expect exact decimal results
   for simple operations, a currency result in HKD, and an error for division
   by zero or unsupported syntax.
6. Add an exact product to Wishlist. Expect a prepared action card and no write
   until the shopper applies it.
7. Remove a whole Cart row with its quantity omitted and with an exact quantity.
   Expect both actions to remove the row rather than leave a zero-quantity item.
8. Pause a product-wide alert, enable a retailer alert, and delete that retailer
   alert. Expect each change to reach its matching service only after apply.
9. Start a combined alert draft for one pack, then select another exact pack.
   Expect the new draft to contain only the second pack's condition and target.
10. Send null and array arguments, then an unknown shopping tool name. Expect
    clear errors and no prepared operation.
11. Try to change a migrated reminder's kind, add an interval to an older rule,
    and add a target price to an unsaved pack. Expect each unsupported change to
    be rejected before confirmation.
12. Return an item card from one Ask turn, then ask a follow-up. Expect the next
    provider request to include the checked card title, product code, and list ID.

The test asserts the response and verifies which service calls occurred. It
uses fixed products, prices, a clock, and Mockito service doubles. It does not
call the external language model or persist these Ask tool cases to H2. The
card context check uses a mocked provider and tool result.
