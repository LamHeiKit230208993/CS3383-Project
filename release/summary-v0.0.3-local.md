# Pricewatch v0.0.3 Local Windows Package

This is a locally built Windows x64 package. It has not been published as a
GitHub release or tagged in Git. It is not the submitted release; the tagged
submitted release is v0.0.2.

## Package

- Package version: `0.0.3`
- Source commit: `a8103e654b73d00f7f7e19d9bc2aa63dd84271b3`
- Maven project version: `0.0.1-SNAPSHOT`
- Java runtime: Temurin OpenJDK 21.0.12.1, bundled
- Spring Boot: 3.4.5
- Format: `jpackage` app-image in a ZIP; no installer required
- Platform: Windows x64
- Artifact: `pricewatch-v0.0.3-windows-x64.zip`
- Contents: `Pricewatch.exe`, bundled Java runtime, `README.txt`, and an
  optional `config\application.properties`
- Size: 77,738,207 bytes
- SHA-256: `FCDE5339335D7CD2BB02A66CD8CED374C78E15B4A5D59629D19E1D893F377F20`

The ZIP contains `Pricewatch.exe`, the application JAR, and the bundled Java
runtime. Users do not need to install Java or Docker. This is a Windows
package, not a standalone JAR or a Windows installer.

The [package guide](Pricewatch-v0.0.3-windows-x64/README.txt) starts with
extracting the ZIP and explains how to set the optional Ask API key. The
included properties file starts blank. The repository ignores that local
file so a key entered after extraction is not accidentally committed.

## Build and verification

Built from the source commit above with JDK 21 and:

```powershell
.\mvnw.cmd clean package
```

All 370 tests passed with 0 failures and 0 errors. The resulting application
JAR has SHA-256:

```text
E83DA87F46ED70EEC628304E1310D99328BE5C4505289D238D14A3F3F378C136
```

The ZIP was extracted and its `Pricewatch.exe` launcher returned HTTP 200 on
`http://127.0.0.1:8080/` with Java and the JDK removed from `PATH`.

## Run the package

Extract the ZIP into a writable folder, open PowerShell in that folder, and
start the launcher:

```powershell
.\Pricewatch.exe
```

Open `http://localhost:8080` in a browser. The app stores its local database
relative to the launcher's working directory, so starting it from the
extracted folder keeps the `data` directory there. Press Ctrl+C in the
launcher console to stop the app.

## Optional Ask API key

The key is optional; the rest of the app works without it. To enable Ask,
edit `config\application.properties` after extracting the ZIP:

```properties
DEEPSEEK_API_KEY_SKU=your-api-key
```

Start the app from the extracted folder with `.\Pricewatch.exe`. The key is
stored as plaintext in this local properties file. Do not commit the real key
or share a ZIP containing it. The source `application.properties` is not the
place for the key.
