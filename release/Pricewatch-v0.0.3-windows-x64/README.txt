PRICEWATCH v0.0.3 - WINDOWS PACKAGE

1. Extract the entire ZIP into a writable folder.
2. Open config\application.properties in Notepad.
3. To enable Ask, put your API key after the equals sign:

   DEEPSEEK_API_KEY_SKU=your-api-key

   Leave the value blank if you do not use Ask. Save the file.
4. Open PowerShell in the extracted folder and run:

   .\Pricewatch.exe

5. Open http://localhost:8080 in your browser.
6. Press Ctrl+C in PowerShell to stop the app.

Java does not need to be installed. The app stores its local database in the
data folder under its working directory. Start it from the extracted folder
to keep that data alongside the package.

The API key is optional and is stored as plain text in
config\application.properties. Keep that file private. Do not commit it or
share a package ZIP after adding a real key.
