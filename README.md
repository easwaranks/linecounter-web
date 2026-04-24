# LineCounter Web

A Spring Boot web application that wraps the **LineCounter** code-analysis tool in a
browser-based UI. Point it at any folder on the server's filesystem, choose which
extensions to skip, and get an instant breakdown of non-blank line counts grouped by
file extension — sorted by volume, with scan duration and per-extension distribution bars.

---

## Table of Contents

1. [Requirements](#requirements)
2. [Quick Start](#quick-start)
3. [Building from Source](#building-from-source)
4. [Running the Application](#running-the-application)
5. [Using the Web UI](#using-the-web-ui)
6. [Project Structure](#project-structure)
7. [Architecture](#architecture)
8. [Configuration](#configuration)
9. [How the Scan Works](#how-the-scan-works)
10. [Error Handling](#error-handling)
11. [Technology Stack](#technology-stack)

---

## Requirements

| Dependency | Version | Notes |
|---|---|---|
| Java (JDK) | 22 or later | Tested with OpenLogic JDK 22.0.2 |
| Apache Maven | 3.9+ | Bundled in `apache-maven-3.9.9/` if not globally installed |
| Network access | — | Required on first build to download Spring Boot dependencies (~22 MB) |

No database, no Docker, no additional runtime needed.

---

## Quick Start

```bash
# 1. Build
mvn package -f linecounter-web/pom.xml

# 2. Run
java -jar linecounter-web/target/linecounter-web-1.0.0.jar

# 3. Open browser
#    http://localhost:8080
```

If Maven is not on your `PATH`, use the local copy:

```bash
# Windows
apache-maven-3.9.9\bin\mvn package -f linecounter-web\pom.xml

# Linux / macOS
./apache-maven-3.9.9/bin/mvn package -f linecounter-web/pom.xml
```

---

## Building from Source

### Clone / navigate to the project

```bash
cd linecounter-web
```

### Compile and package

```bash
mvn package
```

Maven downloads Spring Boot and its dependencies on the first run, then compiles all
sources and produces a self-contained executable JAR:

```
target/linecounter-web-1.0.0.jar   (~23 MB, includes embedded Tomcat)
```

### Skip tests during build

```bash
mvn package -DskipTests
```

### Clean build output

```bash
mvn clean package
```

---

## Running the Application

### From the packaged JAR (recommended)

```bash
java -jar target/linecounter-web-1.0.0.jar
```

### From Maven during development

```bash
mvn spring-boot:run
```

Spring Boot DevTools is included — saving a source file triggers an automatic
application restart without a manual `Ctrl+C` / relaunch cycle.

### Expected startup output

```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
...
 :: Spring Boot ::                (v3.3.4)

INFO  Starting LineCounterApplication v1.0.0
INFO  Tomcat started on port 8080 (http)
INFO  Started LineCounterApplication in 2.3 seconds
```

The application is ready when `Started LineCounterApplication` appears.
Open **http://localhost:8080** in any browser.

### Run on a different port

```bash
java -jar target/linecounter-web-1.0.0.jar --server.port=9090
```

---

## Using the Web UI

### Home page — Scan form

| Field | Required | Description |
|---|---|---|
| **Directory Path** | Yes | Absolute path to the folder to scan (server-side path) |
| **Exclude Extensions** | No | Comma-separated extensions to skip, e.g. `class, jar, dll` |

**Example paths**

```
C:\Projects\MyApp
C:\Users\username\source\repos\MyService
/home/user/projects/backend
/opt/apps/data-pipeline
```

Click **Run Scan** to submit. The form validates that the path field is not blank
and shows an inline error if the path does not exist or is not a directory.

### Results page

After a successful scan the results page shows:

| Section | Description |
|---|---|
| **Info bar** | Scanned path, duration in ms, excluded extensions |
| **Summary cards** | Total Files · Total Non-Blank Lines · Extensions Found · Files Skipped |
| **Results table** | One row per extension: rank, extension badge, file count, line count, share %, distribution bar |
| **Total row** | Grand total across all extensions |
| **Warnings** | List of files skipped due to permission errors or read failures |
| **Actions** | Scan Another Folder · Print / Export |

Results are sorted by **line count descending** — the extension with the most
non-blank lines appears first.

The **distribution bar** shows each extension's share of the total line count as a
proportional inline bar, making it easy to spot dominant file types at a glance.

---

## Project Structure

```
linecounter-web/
├── pom.xml                                         Maven build descriptor
├── README.md                                       This file
│
├── src/main/java/com/linecounter/
│   │
│   ├── LineCounterApplication.java                 Spring Boot entry point (@SpringBootApplication)
│   │
│   ├── controller/
│   │   └── LineCounterController.java              MVC controller
│   │       GET  /      → renders index.html (scan form)
│   │       POST /scan  → calls service, renders result.html
│   │
│   ├── model/
│   │   ├── ScanRequest.java                        Form-binding bean (path, exclude)
│   │   ├── ExtensionStat.java                      Record: extension, fileCount, lineCount
│   │   └── ScanResult.java                         Record: rootPath, stats, totals, warnings, duration
│   │
│   └── service/
│       └── LineCounterService.java                 Core scan logic (Files.walk, line counting)
│
└── src/main/resources/
    ├── application.properties                      Port, Thymeleaf settings
    └── templates/
        ├── index.html                              Scan form (Bootstrap 5, feature cards)
        └── result.html                             Results table, summary cards, warnings
```

---

## Architecture

```
Browser
  │
  │  GET /            POST /scan?path=...&exclude=...
  ▼
LineCounterController          (Spring @Controller)
  │
  │  ScanRequest (validated)
  ▼
LineCounterService             (Spring @Service)
  │
  │  Files.walk()  →  filter  →  countNonBlankLines()
  │  Returns ScanResult record
  ▼
LineCounterController
  │
  │  Model attributes: result, scanRequest
  ▼
Thymeleaf (result.html / index.html)
  │
  ▼
Browser  ←  rendered HTML with Bootstrap 5
```

### Key design decisions

| Decision | Rationale |
|---|---|
| Server-side rendering (Thymeleaf) | No JavaScript framework required; fast, accessible, printable output |
| Records for `ExtensionStat` / `ScanResult` | Immutable data carriers; safe to pass between service and view |
| Constructor injection in controller | Preferred Spring idiom; makes dependencies explicit and testable |
| `Files.walk()` stream pipeline | Lazy traversal; memory-efficient on large trees |
| Warnings collected, not thrown | Permission errors on individual files should not abort the whole scan |

---

## Configuration

All settings live in [`src/main/resources/application.properties`](src/main/resources/application.properties).

| Property | Default | Description |
|---|---|---|
| `server.port` | `8080` | HTTP port the embedded Tomcat listens on |
| `spring.application.name` | `LineCounter Web` | Application name shown in logs |
| `spring.thymeleaf.cache` | `false` | Template reloading without restart (dev convenience) |

Override any property at runtime:

```bash
java -jar target/linecounter-web-1.0.0.jar \
  --server.port=9090 \
  --spring.thymeleaf.cache=true
```

---

## How the Scan Works

`LineCounterService.scan()` executes these steps in order:

1. **Parse excludes** — splits the `exclude` string on commas, trims, lowercases each token into a `Set<String>`.
2. **Resolve path** — converts the input string to an absolute, normalised `Path`; validates it exists and is a directory.
3. **Walk the tree** — `Files.walk(rootPath)` produces a lazy stream of every `Path` under the root.
4. **Filter** — regular files only; files whose extension is in the exclude set are dropped before any I/O.
5. **Count lines** — `Files.newBufferedReader()` reads each file line by line; `String.isBlank()` skips blank lines.
6. **Accumulate** — a `TreeMap<String, long[]>` accumulates `[fileCount, lineCount]` per extension.
7. **Sort** — the final `List<ExtensionStat>` is sorted by `lineCount` descending.
8. **Return** — a `ScanResult` record carries the stats, totals, warnings, and elapsed time back to the controller.

### Blank line definition

A line is blank if `String.isBlank()` returns `true` — i.e. the line is empty or
contains only spaces, tabs, or other Unicode whitespace characters.

### Extension normalisation rules

| Filename | Extension recorded |
|---|---|
| `Main.java` | `java` |
| `README.MD` | `md` (lowercased) |
| `archive.tar.gz` | `gz` (last segment wins) |
| `Makefile` | `(no extension)` |
| `.gitignore` | `(no extension)` (leading dot is not a separator) |
| `file.` | `(no extension)` (nothing after the dot) |

---

## Error Handling

| Situation | Behaviour |
|---|---|
| Path field is empty | Bean Validation (`@NotBlank`) rejects on submit; inline error shown on form |
| Path does not exist | `IllegalArgumentException` caught in controller; error banner shown on form |
| Path is a file, not a directory | Same as above |
| Individual file: permission denied | `AccessDeniedException` caught; file added to warnings list; scan continues |
| Individual file: other I/O error | `IOException` caught; file added to warnings with exception class name; scan continues |
| Unexpected exception | Generic catch block; "Scan failed: …" error banner shown on form |

---

## Technology Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 22 |
| Framework | Spring Boot | 3.3.4 |
| Web layer | Spring Web MVC | (via starter) |
| Templating | Thymeleaf | (via starter) |
| Validation | Jakarta Bean Validation / Hibernate Validator | (via starter) |
| Server | Embedded Apache Tomcat | 10.1.x |
| Build | Apache Maven | 3.9.9 |
| UI styling | Bootstrap 5.3.3 (CDN) | — |
| UI icons | Bootstrap Icons 1.11.3 (CDN) | — |
| Dev tooling | Spring Boot DevTools | (runtime scope) |
