# B Section Test Evidence

This document explains how the tests requested in Part B are covered in this project.

## B.1 Functional Test Cases

| ID | Requested Area | Coverage Type | Where It Is Covered | How It Is Validated |
|---|---|---|---|---|
| TC-001 | Login with valid credentials | Automated E2E | `UserManagementBot.loginAndConfirmUsersPageLoaded` | Executes login with valid credentials and waits for Users page.
| TC-002 | Login with invalid username | Automated Selenium | `EdgeCasesSeleniumTest.invalidUsername_doesNotAllowLogin` | Uses wrong username + valid password, verifies login page remains visible.
| TC-003 | Login with invalid password | Automated Selenium | `EdgeCasesSeleniumTest.invalidPassword_doesNotAllowLogin` | Uses valid username + wrong password, verifies access is denied.
| TC-004 | Login with empty fields | Automated Selenium | `EdgeCasesSeleniumTest.emptyCredentials_doNotAllowLogin` | Submits empty values and validates Users page is not accessible.
| TC-005 | Users table renders correctly | Automated E2E | `UserManagementBot.applyAdminFilterOnWebPage` | Confirms Users page loads and role filtering yields expected row count.
| TC-006 | CSV download content matches table | Automated E2E + CSV checks | `UserManagementBot.downloadAllUsersFile`, `CsvArtifactService.readOriginalUsers` | Validates download and expected data-row count (15 rows).
| TC-007 | Logout behavior | Automated E2E | `UserManagementBot.logoutAndConfirmLoginPage` | Verifies logout returns to login page.
| TC-008 | Download error toast appears/disappears | Manual scenario | `QA_ANALYSIS.md` | Requires forced download failure conditions; documented as manual negative validation.

## B.2 Edge Cases and Negative Testing

| Edge Case | Automated Test | What The Test Does | Expected Outcome |
|---|---|---|---|
| Double-click Download rapidly | `EdgeCasesSeleniumTest.rapidDoubleClickOnDownloadButton_producesValidCsvFile` | Triggers two rapid download clicks and validates resulting CSV row count. | `users.csv` exists and has 15 data rows.
| Direct navigation to Users without valid session | `EdgeCasesSeleniumTest.directNavigationToUsersUrl_afterLogout_doesNotRestoreSession` | Logs in, logs out, re-opens authenticated URL directly. | Users page remains blocked and login page is shown.
| XSS/injection attempt in displayed flow | `EdgeCasesSeleniumTest.xssPayloadsInLoginFields_doNotExecuteJavaScript` | Sends script payloads in login fields and checks no JS alert is triggered. | No script execution and no login bypass.
| CSV special characters (accents, commas, quotes) | `CsvUtilsTest.filterOutRole_withAccentsAndSpecialCharactersInName_preservesFieldValues`, `CsvUtilsTest.writeAndRead_roundtripPreservesAccentsCommasAndQuotes`, `CsvUtilsTest.writeAndRead_roundtripPreservesUnicodeAccents` | Validates filtering and CSV write/read round-trip integrity with special characters. | Data remains intact and correctly encoded.
| Spaces-only login input | `EdgeCasesSeleniumTest.spacesOnlyCredentials_doNotBypassLoginValidation` | Submits whitespace-only credentials. | Login is rejected and Users page is not accessible.
| Back button after logout | `EdgeCasesSeleniumTest.backButtonAfterLogout_doesNotRestoreAuthenticatedSession` | Logs out and presses browser back. | Authenticated page is not restored.

## B.3 Post-Deployment Smoke Test Plan

### Critical Paths Verified

1. Application opens successfully.
2. Valid login reaches Users page.
3. CSV download completes with expected row count.
4. Role filter `Administrador` returns expected rows.
5. Export filtered CSV returns expected row count.
6. Consolidated file is generated and validated.
7. Logout returns to login screen.

### Execution Order

1. Site availability.
2. Authentication.
3. Users data visibility.
4. Download/export flows.
5. Consolidation and validation.
6. Logout and session boundary.

### Pass/Fail Criteria

- Pass: Every step completes with expected page state, files, and row counts.
- Fail: Any mismatch in visibility, navigation, file generation, or data count.

### Automation Strategy

- Main smoke execution: `mvn exec:java`.
- Unit validation for CSV behavior: `mvn test`.
- Selenium negative/edge validations: `mvn test -Pselenium`.
- Execution artifacts: `output/rpa_log.txt`, `output/metrics.txt`, and failure screenshot when applicable.

