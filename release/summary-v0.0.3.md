# Pricewatch v0.0.3 — Windows x64 Package

## Release details

- Release date: 3 December 2026
- Git tag: `v0.0.3`
- Source commit: `a8103e654b73d00f7f7e19d9bc2aa63dd84271b3`
- Maven project version: `0.0.1-SNAPSHOT`
- Java runtime: Temurin OpenJDK 21.0.12.1, bundled
- Spring Boot: 3.4.5
- Platform: Windows x64
- Package: `jpackage` app-image in a ZIP; no installer required
- Artifact: `pricewatch-v0.0.3-windows-x64.zip`
- Artifact size: 77,738,207 bytes
- SHA-256: `0CBC09929911B4FDB8F6292DCD3C1022C073AA875A7EFEDD68FA9265284B8FF0`

This release packages the application as a Windows app-image with its own
Java runtime. A separate Java or Docker installation is not required. The
application behavior is unchanged from v0.0.2; this release adds the
self-contained Windows distribution.

## Build and tests

Built from commit `a8103e654b73d00f7f7e19d9bc2aa63dd84271b3` using JDK 21:

```powershell
.\mvnw.cmd clean package
```

All 370 tests passed with 0 failures and 0 errors. The application JAR
embedded in the package has SHA-256:

```text
E83DA87F46ED70EEC628304E1310D99328BE5C4505289D238D14A3F3F378C136
```

The extracted ZIP was smoke-tested with Java/JDK directories removed from
`PATH`; the app returned HTTP 200. External
`config\application.properties` loading was also verified.

## Run the package

Extract the ZIP into a writable folder, open PowerShell in that folder, and
run:

```powershell
.\Pricewatch.exe
```

Open `http://localhost:8080` in a browser. Press Ctrl+C in PowerShell to stop
the app. See the included `README.txt` for the complete extraction and setup
steps.

## Optional Ask API key

The key is optional; the rest of the app works without it. After extracting,
edit `config\application.properties`:

```properties
DEEPSEEK_API_KEY_SKU=your-api-key
```

The key is stored as plaintext in this local file. Do not commit the real key
or share a ZIP containing it.
