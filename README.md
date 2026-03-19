# RPA Challenge - User Management (Java + Selenium)

This project automates the User Management webapp challenge and generates all expected output files.

## Tech Stack

- Java 21
- Maven
- Selenium WebDriver
- WebDriverManager
- Apache Commons CSV
- JUnit 5

## Prerequisites

- JDK 21+
- Maven 3.9+
- Google Chrome or Microsoft Edge installed
- Internet access to open `https://rpa-test-ivory.vercel.app`

## Console Runner (portable)

Use this runner first. You only need to double-click `run-rpa.bat` at the project root (same level as `README.md`) to execute the project.

Windows launcher (double-click or console):

```bat
.\run-rpa.bat
```

Alternative launcher (same behavior, CMD-compatible):

```bat
.\run-rpa.cmd
```

In the interactive menu:

- Option `1` runs unit tests.
- Option `2` runs Selenium tests.
- Option `3` runs the bot E2E.
- Option `4` shows the status of required generated CSV files.
- Option `5` shows a quick preview (first lines) of those CSV files.
- Option `6` opens the `output` folder in Windows Explorer.

Automatic full run (unit tests + selenium tests + bot + zip):

```bat
.\run-rpa.bat -AutoAll
```

Automatic run without Selenium tests:

```bat
.\run-rpa.bat -AutoAll -SkipSelenium
```

PowerShell direct runner (optional):

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\run-rpa.ps1
```

## Run Tests

```powershell
mvn test
```

## Run Bot

Default run (uses internal defaults):

```powershell
mvn exec:java
```

Run with explicit browser:

```powershell
mvn exec:java -Dbrowser=edge
mvn exec:java -Dbrowser=chrome
```

## Runtime Configuration

The bot reads runtime values from Java system properties (with sane defaults):

- `baseUrl` (default: `https://rpa-test-ivory.vercel.app`)
- `username` (default: `admin`)
- `password` (default: `admin123`)
- `browser` (default: `chrome`)
- `uiTimeoutSec` (default: `20`)
- `downloadStartTimeoutSec` (default: `3`)
- `downloadTimeoutSec` (default: `5`)
- `downloadRetries` (default: `3`)
- `outputDir` (default: `./output`)

Example:

```powershell
mvn exec:java -Dbrowser=edge -DuiTimeoutSec=25 -DdownloadStartTimeoutSec=5 -DdownloadTimeoutSec=12 -DoutputDir=output
```

## Generated Outputs

The bot writes files in `output/`:

- `users.csv`
- `filtered_users.csv`
- `users_administrador.csv`
- `consolidated_users.csv`
- `rpa_log.txt`
- `metrics.txt`
- `error_screenshot.png` (only on failures)

## Submission Package

Create the final deliverable zip with the requested name:

```powershell
.\run-rpa.bat -AutoAll -CandidateName Geovanni_Villagran
```

## Notes

- The bot validates row counts for all CSV files.
- Consolidated file is compared against the original CSV by exact row multiset (order independent).
- If UI locators change in the target webapp, adjust selectors in `src/main/java/com/guatemala/challenge/workflow/ui/`.

