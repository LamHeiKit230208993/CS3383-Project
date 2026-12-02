# TC-PERSONAL-001 · Personal data export and reset

Use a dedicated in-memory H2 database with the checked sample. Seed a default
list and an imported copy, a wishlist entry, tracking with an observation
and alert, a reminder, a budget, display and notification preferences, and two
separate browser sessions with Ask chats. The imported copy references a product
that is absent from the catalogue.

1. Open Personal data and export its JSON. Check all record categories, the
   saved quantity, checked state, retailer choice, and missing-product
   display name. Check that the export contains the requesting session's
   chat, including DeepSeek text and the saved price card with its exact
   product, retailer, amount and retrieval time. Check that a full catalogue
   is absent from the file.
2. Open the reset confirmation, then return to Personal data. Check that the
   overview has the same list and item counts. Submit the reset without
   confirmation and check the confirmation error and retained settings.
   In Chrome, start from desktop Settings and use Cancel to return to the
   Personal data section. Confirming reset from there also returns to the section.
3. Use a temporary foreign key to block deletion of the imported-only product
   at the end of the reset. Submit a confirmed reset and check that the
   failure preserves the lists, preferences, tracking flag, and session chat.
4. Remove the temporary constraint and confirm reset. Check that personal
   records and the imported-only product are cleared. Check that the source
   catalogue, lowest price, and import metadata are still available. Check
   that the requesting session is invalidated and the other session remains
   active.

The test uses a local chat fixture and makes no external price or chat calls.
It tests HTTP routes and H2 transactions. The Chrome suite also follows the
actual confirmation and download controls.
It creates an independent price rule, verifies its export and the linked price
event, and checks that confirming reset clears both.

Source [PersonalDataControllerTest](../../../src/test/java/com/pricewatch/web/PersonalDataControllerTest.java).

With no Ask session, submit Reset from Settings with and without confirmation.
The unconfirmed request must keep the Cart and return to the Settings-linked
confirmation page. The confirmed request clears the Cart, preserves the
accepted catalogue and product, and returns to the Personal data section.
