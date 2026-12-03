# TC-PACKAGE-001 — Extract and run the Windows package

Source: [package README](../../../release/Pricewatch-v0.0.3-windows-x64/README.txt).

## Purpose and setup

Verify the local `jpackage` ZIP contains its launcher, bundled runtime,
configuration template, and run guide, and starts without Java installed
separately. Use Windows x64 and the locally built
`pricewatch-v0.0.3-windows-x64.zip`. Do not use a real API key for the smoke
test.

## Steps and expected result

1. Extract the ZIP into a writable folder. The extracted root contains
   `Pricewatch.exe`, `README.txt`, and `config\application.properties`.
2. In a temporary test copy, leave `DEEPSEEK_API_KEY_SKU` blank and add
   `server.port=18080` to `config\application.properties`.
3. Open PowerShell in the extracted folder and start `.\Pricewatch.exe`, with
   Java/JDK directories absent from `PATH`.
4. Open `http://127.0.0.1:18080/`. The page returns HTTP 200, confirming the
   external config file was loaded.
5. Stop the app with Ctrl+C. For a real Ask key, edit the local properties
   file, save it, and restart the app.

## Limits

This smoke test verifies package startup and the location of the external
configuration file. It does not authenticate against the Ask provider or
validate a user's API key. The properties file is plaintext and must not be
committed or shared after a real key is added.
