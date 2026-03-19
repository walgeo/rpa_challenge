# QA Analysis - User Management Webapp

## B.1 Functional Test Cases

| ID | Description | Steps | Expected Result | Automated Test |
|---|---|---|---|---|
| TC-001 | Login with valid credentials | 1) Open app 2) Enter `admin` / `admin123` 3) Click Login | Users screen is shown, table is visible, no auth error | `UserManagementBot.loginAndConfirmUsersPageLoaded` (bot E2E) |
| TC-002 | Login with invalid username | 1) Open app 2) Enter wrong username + valid password 3) Click Login | Login fails, user remains on login screen, error message is shown | `EdgeCasesSeleniumTest.invalidUsername_doesNotAllowLogin` |
| TC-003 | Login with invalid password | 1) Open app 2) Enter valid username + wrong password 3) Click Login | Login fails, user remains on login screen, error message is shown | `EdgeCasesSeleniumTest.invalidPassword_doesNotAllowLogin` |
| TC-004 | Login with empty fields | 1) Open app 2) Leave both fields empty 3) Click Login | Validation prevents submit or login fails with clear message | `EdgeCasesSeleniumTest.emptyCredentials_doNotAllowLogin` |
| TC-005 | Users table renders correctly | 1) Login 2) Read table | 15 rows displayed, expected columns present, values not truncated | `UserManagementBot.applyAdminFilterOnWebPage` validates row count (bot E2E) |
| TC-006 | Download CSV content matches table | 1) Login 2) Click Download CSV 3) Open `users.csv` | Header matches table columns, 15 data rows, values match UI data | `UserManagementBot.downloadAllUsersFile` + `csvArtifactService.readOriginalUsers` (bot E2E) |
| TC-007 | Logout behavior | 1) Login 2) Click Logout | Returns to login screen, session is cleared, protected page cannot be accessed directly | `UserManagementBot.logoutAndConfirmLoginPage` (bot E2E) |
| TC-008 | Download error toast lifecycle | 1) Force download failure (network off / blocked permissions) 2) Trigger download | Error toast appears with meaningful text and disappears after expected timeout | **Manual only** — requires network-level interception not feasible with Selenium alone |

## B.2 Edge Cases and Negative Testing

Each case has an automated test in the project that validates it.

### EC-001 — Rapid double-click on Download CSV button

- **Risk**: duplicate downloads, race conditions, corrupted or missing output file.
- **Automated test**: `EdgeCasesSeleniumTest.rapidDoubleClickOnDownloadButton_producesValidCsvFile`
- **How it is tested**: logs in, deletes any existing `users.csv`, clicks the Download button twice in rapid succession, waits for the file to appear, and asserts it has exactly 15 data rows.
- **Pass criterion**: `users.csv` exists and contains 15 valid data rows after the double-click.

### EC-002 — Direct navigation to the Users page without logging in

- **Risk**: broken access control — authenticated content served to unauthenticated users.
- **Automated test**: `EdgeCasesSeleniumTest.directNavigationToUsersUrl_afterLogout_doesNotRestoreSession`
- **How it is tested**: logs in to capture the authenticated URL, logs out properly, then navigates directly to that URL and asserts the login page is shown and the users page is not.
- **Pass criterion**: login page visible, users page not accessible.

### EC-003 — XSS and injection payloads in login fields

- **Risk**: JavaScript execution through unsanitized input fields.
- **Automated test**: `EdgeCasesSeleniumTest.xssPayloadsInLoginFields_doNotExecuteJavaScript`
- **How it is tested**: submits `<script>alert('xss')</script>` as username and `<img src=x onerror=alert(1)>` as password, then asserts no JavaScript alert dialog was triggered and the login page remains visible.
- **Pass criterion**: no alert dialog, login page still shown, users page not accessible.

### EC-004 — CSV special characters (accents, commas, quotes)

- **Risk**: malformed CSV output when field values contain delimiters or multi-byte characters.
- **Automated tests**:
  - `CsvUtilsTest.filterOutRole_withAccentsAndSpecialCharactersInName_preservesFieldValues` — asserts field values with commas, quotes, and accents survive the filter operation intact.
  - `CsvUtilsTest.filterOutRole_roleMatchingIsCaseInsensitive` — asserts role comparison is case-insensitive regardless of locale.
  - `CsvUtilsTest.writeAndRead_roundtripPreservesAccentsCommasAndQuotes` — writes a CSV with commas and quotes inside fields and reads it back, asserting full data integrity.
  - `CsvUtilsTest.writeAndRead_roundtripPreservesUnicodeAccents` — same round-trip for names with accented Unicode characters from different languages.
- **Pass criterion**: all field values survive write→read round-trip without mutation or loss.

### EC-005 — Login form submitted with spaces-only input

- **Risk**: authentication bypass if the backend does not trim whitespace before validation.
- **Automated test**: `EdgeCasesSeleniumTest.spacesOnlyCredentials_doNotBypassLoginValidation`
- **How it is tested**: submits `"   "` as both username and password, then asserts the login page remains visible and the users page is not accessible.
- **Pass criterion**: login rejected, login page still shown.

### EC-006 — Browser back button after logout

- **Risk**: stale cached page restores authenticated session without re-authentication.
- **Automated test**: `EdgeCasesSeleniumTest.backButtonAfterLogout_doesNotRestoreAuthenticatedSession`
- **How it is tested**: logs in, logs out, presses the browser back button, and asserts the authenticated users page is not restored.
- **Pass criterion**: users page not shown after pressing back post-logout.

---

## B.3 Post-Deployment Smoke Test Plan

### Critical Paths

1. App is reachable and static assets load.
2. Valid login works.
3. Users table loads with expected columns and non-zero rows.
4. Download CSV works and file has header + 15 rows.
5. Role filter `Administrador` returns exactly 3 rows.
6. Export filtered CSV works and file has header + 3 rows.
7. Logout works and protected route cannot be accessed after logout.

### Execution Order

1. Health and accessibility checks.
2. Authentication checks.
3. Core user table and filter checks.
4. CSV export checks.
5. Logout and session checks.

### Pass/Fail Criteria

| Check | Pass | Fail |
|---|---|---|
| App loads | Login form visible within 5 s | Timeout or blank page |
| Valid login | Users table visible after submit | Error page or redirect loop |
| Users table | 15 rows visible, all expected columns present | Row count mismatch or missing columns |
| Download CSV | `users.csv` exists, 15 data rows | File missing or row count wrong |
| Role filter | Exactly 3 rows visible after selecting Administrador | Wrong row count |
| Export CSV | `users_administrador.csv` exists, 3 data rows | File missing or row count wrong |
| Logout | Login page shown, direct URL post-logout shows login | Users page accessible after logout |

### Automation

The full smoke path is automated end-to-end by the bot itself (`mvn exec:java`). After each run:

- `output/rpa_log.txt` records each step with timestamp.
- `output/metrics.txt` reports step durations and overall `SUCCESS` / `FAILURE` status.
- `output/error_screenshot.png` is saved on any failure.

The B.2 edge case tests (`EdgeCasesSeleniumTest`) complement the smoke suite by validating security and robustness paths. Run them with:

```powershell
mvn test -Pselenium
```

Unit tests (CSV logic) run with the default `mvn test` command and do not require a browser.
