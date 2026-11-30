# Khaata — Software Requirements Specification (SRS v1.3)

> Source of truth: `Khaata_SRS_v1.3.docx` (30 November 2026). This Markdown file is a developer-friendly copy for Codex.
> Keep it synchronized with the approved SRS when requirements change.

| DOCUMENT VERSION | 1.3 |
| --- | --- |
| DATE | 30 November 2026 |
| PLATFORM | Android · Offline-first |
| STAKEHOLDER | Construction Contractor (single user) |
| STATUS | Consolidated baseline — technical design decisions pending |

Prepared from the contractor interview, three requirement-validation rounds, and the approved wage-cycle update.

Primary objective: replace register-based project and labor records with a practical Android application.

# Document control

| Item | Details |
| --- | --- |
| Document owner | Khaata project |
| Source | 20 requirement-interview answers + 3 validation rounds |
| Baseline | Labor attendance and weekly wages are the first delivery priority |
| Approval status | Stakeholder decisions recorded; remaining technical assumptions listed in §12 |

## Revision highlights

| Area | Approved decision |
| --- | --- |
| Wage period | Thursday 00:00 to following Thursday 00:00 (end exclusive); exactly 7 days |
| Wage rate | Daily rate; half-day amount entered manually |
| Worker assignment | One active project per worker at a time |
| Payments / advances | Custom payment date and amount; advances deducted at next weekly settlement |
| Labor costs | Contractor controls when earned labor wages are posted as project costs |
| Backup / security | Offline manual local backup; file is not password-protected; PIN + optional fingerprint |
| Receipts and bills | Use camera or gallery to attach receipt/bill photos to project expenses and client payments |
| Excluded | Building material inventory, payment reminders, multi-user collaboration |

# 1. Introduction

## 1.1 Purpose

This document specifies functional requirements, quality requirements, data entities, business rules, user stories, acceptance criteria and MVP delivery milestones for Khaata, an Android application for construction contractors. It is intended to guide software design, implementation, QA and stakeholder validation.

## 1.2 Problem statement

The stakeholder currently records information in registers or diaries while managing two to three construction projects. A major pain point is tracking costs across multiple sites. Paper-based records complicate labor attendance, weekly wage settlement, advances, client installments, financial review and locating receipts.

## 1.3 Product goals

- Maintain independent, organized records for each construction site.
- Record daily labor attendance and calculate wages accurately.
- Allow flexible wage payments while automatically applying outstanding advances at settlement.
- Track project expenses, client payments, budgets and estimated profit.
- Capture and retain receipt/bill photos linked to the correct project.
- Provide useful offline reports and manual data backup/restore.

## 1.4 Scope

| Included | Excluded |
| --- | --- |
| Projects, stages, progress, notes and photos | Building material tracking and supplier inventory |
| Workers, attendance, wages, advances and payments | Automatic payment reminders |
| Expenses, client installments, financial summaries | Multi-user accounts, online payment gateway |
| Camera/gallery receipt attachments, PDF reports | Mandatory cloud sync or internet access |
| Local offline storage, local backup, PIN/biometrics | GPS/biometric worker attendance |

# 2. Users and operating context

- **CTX-01** — Primary user.  A single construction contractor administers projects and labor records. Multi-role access is not required in the initial product.
- **CTX-02** — Typical workload.  The application should support approximately 2–3 simultaneous projects and 1–20 workers on an individual project. Database limits should not be artificially fixed to those numbers.
- **CTX-03** — Device and language.  Target Android smartphones with an English interface; minimum Android version is not yet confirmed.
- **CTX-04** — Connectivity.  Core data entry, calculation, browsing, document capture, PDF generation and local backup must function without internet access.

# 3. Functional requirements

Each requirement below is normative unless marked “Proposed”. Identifiers are stable for implementation and testing.

## 3.1 Projects and progress

- **FR-001** — Create project.  Create a project with name, site location, client details, expense budget, contract value, dates, description, notes and project photos.
- **FR-002** — Independent records.  Keep worker, attendance, expense, payment, attachment and progress information separate for every project.
- **FR-003** — Edit project.  Permit project details and the contract value to be updated; existing recorded transactions shall remain intact.
- **FR-004** — Project status.  Support Pending, Ongoing, Completed and Archived states.
- **FR-005** — Construction stages.  Provide predefined stages Foundation, Structure and Finishing, with a project-level stage status.
- **FR-006** — Progress percentage.  Allow the contractor to set a project completion percentage of 0–100.
- **FR-007** — Project files.  Allow project notes and photos to be saved and viewed offline.
- **FR-008** — Archive.  Archive completed projects while preserving their labor, payments, receipts and expenses for viewing and reports.

## 3.2 Workers and assignments

- **FR-009** — Worker profile.  Register a worker with name, phone, trade/skill and daily wage rate.
- **FR-010** — Single active assignment.  A worker must belong to only one active project at any given time.
- **FR-011** — Transfer worker.  End an existing worker assignment before creating the next one; old attendance and expenses remain with the original project.
- **FR-012** — Wage-rate history.  Allow wage-rate edits without silently recalculating previously earned historical wages.
- **FR-013** — Worker ledger.  Display earned wages, advances, wage payments and unsettled balances with dated transaction history.
- **FR-014** — Archive worker.  Archive inactive workers without erasing their history.

## 3.3 Attendance and half-day amounts

- **FR-015** — Daily statuses.  Record Present, Absent or Half-day for each active worker.
- **FR-016** — Project attendance.  Enter attendance for a selected site and date, including previous dates where corrections are needed.
- **FR-017** — Edit attendance.  Allow historical entries to be edited. Changes affecting a settled wage period must produce an explicit adjustment or correction review.
- **FR-018** — Manual half-day amount.  For Half-day status, require the contractor to enter that day’s payable amount manually, rather than assuming 50% of the daily rate.
- **FR-019** — Attendance browsing.  View and filter attendance by date, project and worker.
- **FR-020** — Uniqueness.  Prevent more than one attendance entry for the same worker, assigned project and calendar date.

## 3.4 Wage calculation, settlement and payments

- **FR-021** — Daily wage basis.  Use a daily worker wage rate denominated in PKR.
- **FR-022** — Seven-day pay period.  Calculate wages for seven-day periods that start Thursday 00:00 local time and end just before the next Thursday 00:00.
- **FR-023** — Gross earnings.  Calculate earned wages as full paid days × applicable daily rate plus all contractor-entered half-day amounts; absent days add zero.
- **FR-024** — Weekly review.  Show full days, absences, half-days, gross wages, advance allocation, wage payments and current balance for the chosen period.
- **FR-025** — Issue advance.  Record dated worker advances, linked to their worker and project.
- **FR-026** — Deduct advances.  Automatically apply unsettled advances to the next weekly wage settlement once; carry any remaining advance amount forward.
- **FR-027** — Custom payment.  Allow the contractor to record full or partial wage payments with a freely selected payment date and amount, independent of the Thursday wage boundary.
- **FR-028** — Balance ledger.  Maintain a clear distinction between earned wages, advances, deductions and actual paid cash, and calculate outstanding amounts without double counting.
- **FR-029** — Payment history.  Show dated wage payments and advance entries for each worker.
- **FR-030** — Settlement corrections.  Avoid silent mutation of finalized payments; attendance or wage corrections after settlement shall be handled using reviewed adjustments.

**Wage-cycle convention “Thursday to Thursday” is defined as Thursday 00:00 up to, but not including, the next Thursday 00:00. It includes seven attendance dates (Thursday through Wednesday). This is a proposed precise interpretation of the stakeholder wording.**

## 3.5 Expenses, receipt photos and project documents

- **FR-031** — Record expense.  Create an expense against exactly one project with amount, transaction date, category and optional description.
- **FR-032** — Receipt capture.  Let the contractor take a new photo with the device camera or attach an existing photo from the gallery/files when adding or editing a project expense.
- **FR-033** — Bill linkage.  Save every expense receipt or bill photo with a clear relationship to its project and expense; it must not appear under an unrelated project.
- **FR-034** — View attachments.  Open saved receipt/bill images from the related expense record, with enough context to identify amount, date and category.
- **FR-035** — Edit expense.  Allow authorized correction of amounts, notes, categories, dates and associated images; preserve transaction consistency.
- **FR-036** — Expense filters.  Filter recorded transactions by date/date range, project and transaction type.
- **FR-037** — Labor-cost posting.  Show calculated labor earnings that have not been posted to project expenses; the contractor chooses when to post them.
- **FR-038** — No duplicate cost.  Wage payments and advance allocations shall not create second expense entries for labor amounts already posted as project costs.
A separate Documents & Receipts gallery for unrelated standalone documents is not part of the approved baseline; it may be considered after stakeholder confirmation.

## 3.6 Client payments and receipts

- **FR-039** — Client installment.  Record payments from a project client with amount, date, installment/reference and notes.
- **FR-040** — Client receipt capture.  Allow receipt or bill images to be captured from the camera or chosen from the gallery/files and attached to each client payment.
- **FR-041** — Payment history.  Provide a chronological history of payments for each project, including access to attached receipt photos.
- **FR-042** — Outstanding client balance.  Calculate current contract value minus the sum of received client payments.
- **FR-043** — Edit contract value.  Allow direct updating of contract value while retaining previously recorded payment transactions.

## 3.7 Finance and dashboard

- **FR-044** — Separate figures.  Store expense budget separately from client contract value.
- **FR-045** — Project costs.  Calculate posted project costs from non-labor expenses plus labor wage costs specifically posted by the contractor.
- **FR-046** — Estimated profit.  Show estimated profit = current contract value − total posted project costs; flag when earned labor costs remain unposted.
- **FR-047** — Remaining budget.  Calculate remaining expense budget = budget − total posted project costs.
- **FR-048** — Financial overview.  Show total project costs, labor costs, other costs, received client payments, client balances, worker balances, budget and estimated profit.
- **FR-049** — Home dashboard.  Show an overview of active projects, progress, labor expenses, other expenses and balances.
- **FR-050** — Project navigation.  Allow entry into individual project records from the dashboard.

## 3.8 Reports and sharing

- **FR-051** — Attendance report.  Generate attendance reports per project with selected date range and relevant worker attendance.
- **FR-052** — Wage report.  Generate weekly wage reports showing wages, advances, paid amounts and balances.
- **FR-053** — Expense report.  Generate categorized project expense reports for selected periods.
- **FR-054** — Project summary report.  Generate a project-level report covering progress, budget, contract value, expenses, payments and estimated profit.
- **FR-055** — Period selection.  Support daily, weekly and monthly time periods as appropriate for each report type.
- **FR-056** — PDF export.  Generate each report type as a PDF locally without a network connection.
- **FR-057** — Android share.  Share exported PDFs using the Android share sheet (including WhatsApp when installed).

## 3.9 Offline backup, restore and security

- **FR-058** — Offline functions.  All core workflows, including photos, reports and records, work without an internet connection.
- **FR-059** — Local persistence.  Store structured records and linked attachment files in local device storage using app-controlled persistence.
- **FR-060** — On-demand backup.  Allow the contractor to initiate a manual backup at any chosen time; no automatic backup schedule is required.
- **FR-061** — Local destination.  Use Android’s supported file-selection/document APIs to save the backup at a locally accessible device destination.
- **FR-062** — Unencrypted export.  Export an unencrypted, password-free backup, with a clear warning that possession of the file may disclose sensitive records.
- **FR-063** — Complete backup.  Include projects, workers, attendance, wage records, expenses, client payments, notes, receipt/bill photos and required application metadata.
- **FR-064** — Restore.  Allow the contractor to import a compatible backup and restore its structured records and photo attachments.
- **FR-065** — Validate restore.  Check integrity and format compatibility before replacing data, and preserve a valid original dataset if the restore fails.
- **FR-066** — App PIN.  Protect access to the application through a user-defined PIN; do not store the PIN in plaintext.
- **FR-067** — Biometric unlock.  Allow device-backed fingerprint authentication when Android hardware and enrollment permit.
- **FR-068** — Biometric PIN reset.  Allow reset of the app PIN after successful previously configured fingerprint authentication, subject to Android security capabilities.
- **FR-069** — Private app storage.  Limit ordinary access to application-private data; recognize that deliberately exported unencrypted backups are not protected by the app PIN.

# 4. Business rules and calculations

| Rule | Specification |
| --- | --- |
| BR-01 | A worker has no overlapping active project assignments. |
| BR-02 | Wage week is Thursday–Wednesday inclusive; next Thursday starts the next period. |
| BR-03 | Full day earns the daily rate applicable on that date; absence earns PKR 0. |
| BR-04 | Half-day earns the exact manually entered amount. |
| BR-05 | Advances are allocated at the next weekly settlement once; unused advance carries forward. |
| BR-06 | Contractor can choose dates and amounts of wage payments; payment is not forced by the wage week. |
| BR-07 | Worker amounts are ledger-derived; advance, allocation and payment events are distinct. |
| BR-08 | Labor earnings enter project expenses only through the contractor-controlled posting workflow. |
| BR-09 | Estimated profit uses posted costs and must flag unposted earned labor costs. |
| BR-10 | Budget and client contract value are separate; contract edits do not alter prior payments. |
| BR-11 | Archived records remain accessible for historical reporting. |
| BR-12 | Receipt photos are linked to their project and parent transaction, and included in backup. |

## 4.1 Formula reference

- Gross wages  .  (Number of full days × effective daily rate) + sum(manually entered half-day amounts)
- Next settlement net due  .  max(0, gross wages − allocated outstanding advances − wage payments allocated to the period)
- Advance carried forward  .  max(0, total unsettled advances − advance amount applied to the settlement)
- Client outstanding balance  .  Current contract value − sum(client payments received)
- Remaining expense budget  .  Expense budget − total posted project costs
- Estimated profit  .  Current contract value − total posted project costs
All PKR calculations should use exact integer minor units or a fixed decimal type. Negative net amounts must be presented as credits/advance balances, not as a negative cash payment.

# 5. Non-functional requirements

| ID | Quality | Requirement |
| --- | --- | --- |
| NFR-001 | Usability | English language, clear labels, minimal steps for attendance and payments. |
| NFR-002 | Offline availability | Core operations and report generation available without data connectivity. |
| NFR-003 | Performance (proposed) | Routine screens should load within 2 s on an agreed reference Android device. |
| NFR-004 | Save latency (proposed) | A typical attendance or payment save should finish within 1 s on reference hardware. |
| NFR-005 | Integrity | Financial updates must be atomic; related records may not be partially written. |
| NFR-006 | Precision | Financial amounts and arithmetic must avoid binary floating-point inaccuracies. |
| NFR-007 | Confidentiality | Private app data protected; app PIN hashed/secured using recommended platform APIs. |
| NFR-008 | Biometric security | Use Android biometric authentication APIs, not custom fingerprint matching. |
| NFR-009 | Backup reliability | A valid backup restores records and images; failed restore preserves original data. |
| NFR-010 | Capacity | Support at least 3 active projects and at least 20 workers per project; allow more if device resources permit. |
| NFR-011 | Compatibility | Minimum Android OS release to be selected and tested before release. |
| NFR-012 | Maintainability | Separate project, labor, finance, report and backup modules. |
| NFR-013 | Accessibility | Readable typography, clear contrast and usable tap targets on supported phones. |
| NFR-014 | Privacy / backup | Warn clearly that unencrypted backup exports are readable if obtained by others. |

# 6. User stories

- **US-01** — Project management.  As a contractor, I want separate project records so that information from different sites never gets mixed.
- **US-02** — Project management.  As a contractor, I want project details, notes and photos so that I can review site information from my phone.
- **US-03** — Project management.  As a contractor, I want project stages and percentage progress so that I can track construction work.
- **US-04** — Labor.  As a contractor, I want worker profiles and one active project assignment so that costs go to the correct site.
- **US-05** — Labor.  As a contractor, I want to record present, absent and half-day attendance so that daily work is documented.
- **US-06** — Labor.  As a contractor, I want to set a half-day amount manually so that wages match my arrangement with the worker.
- **US-07** — Wages.  As a contractor, I want Thursday-to-Thursday wage summaries so that the app follows my pay cycle.
- **US-08** — Wages.  As a contractor, I want advances automatically applied at settlement so that I do not deduct them twice.
- **US-09** — Wages.  As a contractor, I want custom payment dates and partial amounts so that I can pay workers flexibly.
- **US-10** — Wages.  As a contractor, I want worker payment history and balances so that I can settle disputes.
- **US-11** — Expenses.  As a contractor, I want expenses categorized per project so that I can identify spending at each site.
- **US-12** — Receipts.  As a contractor, I want to take photos of receipts and bills and attach them to project expenses so that proof is easy to find.
- **US-13** — Client payments.  As a contractor, I want installments and receipt images recorded so that I know how much clients owe me.
- **US-14** — Finance.  As a contractor, I want to choose when labor wages count as project costs so that I control my posting workflow.
- **US-15** — Finance.  As a contractor, I want budget, contract value and estimated profit displayed separately so that I can assess projects.
- **US-16** — Dashboard.  As a contractor, I want a summary of site status, labor costs and balances so that I can review my work quickly.
- **US-17** — Reports.  As a contractor, I want attendance, wages, expense and project-summary PDFs so that I can review and share records.
- **US-18** — Offline.  As a contractor, I want to use the app without internet so that I can work at any site.
- **US-19** — Backup.  As a contractor, I want manual local backup and restore so that I can recover my data.
- **US-20** — Security.  As a contractor, I want PIN and fingerprint protection so that my records are not easily accessed by others.

# 7. Logical data model

| Entity | Representative fields |
| --- | --- |
| Project | project_id, name, location, client_id, budget_pkr, contract_value_pkr, status, completion_pct, dates, archived_at |
| Client | client_id, name, contact |
| Worker | worker_id, name, phone, trade, current_daily_rate_pkr, archived_at |
| WorkerAssignment | assignment_id, worker_id, project_id, start_date, end_date |
| WageRateHistory | rate_id, worker_id, rate_pkr, effective_from |
| Attendance | attendance_id, assignment_id, date, status, applied_rate_pkr, half_day_amount_pkr |
| WagePeriod | period_id, starts_at, ends_at_exclusive |
| WageSettlement | settlement_id, assignment_id, period_id, earned_pkr, advance_applied_pkr, status |
| LaborTransaction | transaction_id, worker_id, project_id, type, date, amount_pkr, note, settlement_id |
| AdvanceAllocation | allocation_id, advance_transaction_id, settlement_id, amount_pkr |
| LaborCostPosting | posting_id, assignment_id, period_id, amount_pkr, posted_at |
| Expense | expense_id, project_id, category_id, date, amount_pkr, note |
| ExpenseCategory | category_id, name |
| ClientPayment | payment_id, project_id, amount_pkr, date, reference, note |
| ProjectStage | stage_id, project_id, stage_type, status |
| Attachment | attachment_id, project_id, owner_type, owner_id, local_path, MIME_type, captured_at |
| BackupMetadata | backup_id, format_version, created_at, checksum |

## 7.1 Integrity rules

- Each attendance entry must correspond to a valid project assignment and one unique date.
- Active assignments for the same worker must not overlap.
- Wage period boundaries must not overlap; Thursday belongs to the new period.
- Advance allocations may never exceed the remaining value of the underlying advance.
- Each photo attachment must have a valid project and parent record; archived parents retain attachments.
- Wage expense postings must be idempotent or protected against duplicate creation.
- Changing a daily wage must not alter previously recorded historical earnings.
- Backup validation must verify the database and attachment manifest before replacing active data.

# 8. Acceptance criteria

- **AC-01** — Independent projects.  Recording PKR 2,000 against Project A does not change Project B’s expense totals.
- **AC-02** — Worker assignment.  A worker already assigned to active Project A cannot also have an overlapping active assignment on Project B.
- **AC-03** — Thursday period.  Attendance dated Thursday belongs to the week beginning that Thursday, not the week that ended at 00:00.
- **AC-04** — Half-day.  A half-day with manually entered PKR 700 adds exactly PKR 700 to gross wages regardless of normal daily rate.
- **AC-05** — Weekly calculation.  Daily rate PKR 1,500; five full days + one PKR 700 half-day + one absence = PKR 8,200 gross wages.
- **AC-06** — Advance deduction.  Gross wages PKR 8,200 with PKR 2,000 unsettled advance = PKR 6,200 due before other payments; allocation is recorded once.
- **AC-07** — Custom payment.  The contractor may record a PKR 3,000 wage payment on Tuesday without changing the wage period.
- **AC-08** — Receipt capture.  A photographed expense bill saved under Project A can be viewed from that expense and appears only for Project A.
- **AC-09** — Client balance.  A PKR 500,000 contract with PKR 200,000 received shows PKR 300,000 outstanding.
- **AC-10** — Labor cost posting.  Posting a wage cost once changes project expenses once; later cash payment does not duplicate that expense.
- **AC-11** — Offline PDF.  An attendance or wage report can be generated to PDF while the device has no internet connection.
- **AC-12** — Backup restore.  Restoring a valid backup recovers project records and associated receipt images; invalid files do not overwrite the current dataset.
- **AC-13** — Archive.  Archived workers and projects remain accessible in reports and historical searches.
- **AC-14** — PIN recovery.  Where biometric PIN reset is enabled, a successful supported biometric challenge allows setting a new PIN; failed authentication does not.

# 9. MVP priorities and milestones

**MVP priority The first usable release prioritizes: Project → Worker → Attendance → Thursday-week wages → Advances → Custom Payments → Worker History → Manual Backup. Finance, complete reporting and biometrics follow in later milestones.**

| Stage | Milestone | Deliverables |
| --- | --- | --- |
| M01 | Foundation | Android application skeleton, navigation, local database and PIN setup. |
| M02 | Projects | Create/edit projects, list projects, separate records and archive projects. |
| M03 | Workers | Worker profiles, daily wage rates, single active assignment and worker archiving. |
| M04 | Attendance | Present/absent/half-day entries, manual half-day pay, edit and history. |
| M05 | Weekly wages | Thursday-week computation, advance settlement, custom partial payments and worker ledger. |
| M06 | MVP hardening | Local manual backups, restore, labor workflow tests and correction handling. |
| M07 | Finance and receipts | Project expenses, camera/gallery bill photos, client payments and manual cost posting. |
| M08 | Progress and dashboard | Stages, completion percentage, financial summaries and project overview. |
| M09 | Reports and biometrics | Four report types, PDF/share, fingerprint unlock and supported PIN recovery. |
| M10 | QA and release | Device testing, offline/restore tests, performance checks and release APK. |

# 10. Requirement traceability

| Evidence source | Covered requirement areas |
| --- | --- |
| Interview Part 1 (Q1–5) | Separate projects, project details, notes and photos |
| Interview Part 2 (Q6–10) | Progress, worker profiles, attendance, weekly wages and advances |
| Interview Part 3 (Q11–15) | Expense receipt photos, client installments, budget and cost tracking; no reminders |
| Interview Part 4 (Q16–20) | Dashboard, reports, offline storage, PIN/biometrics, MVP priority |
| Validation Round 1 | Daily wage rate; original weekly rule superseded by final Thursday amendment |
| Validation Round 2 | One active worker assignment; manual half-day; stages; archiving; estimated profit |
| Validation Round 3 | Local unencrypted backup, separate PDFs, 1–20 workers, manual cost posting |
| Final stakeholder amendment | Thursday-to-Thursday wages and configurable wage payment amounts/dates |
| Receipt follow-up | Take camera photos of bills/receipts and associate with project transactions |

# 11. Risks and constraints

- **R-01** — Unencrypted backups.  Backup files can expose phone numbers, transaction records and receipt images. User must acknowledge this at export; optional encryption can be revisited later.
- **R-02** — Manual labor-cost posting.  Profit can be overstated until earned labor costs are posted. The app must show a clear “unposted labor cost” figure and warning.
- **R-03** — Historical corrections.  Changing attendance after settlement may affect balances. Use explicit reviewed adjustments and maintain original cash-payment facts.
- **R-04** — Lost PIN / biometrics.  A hardware change or unavailable fingerprint can prevent biometric PIN recovery. No other reset approach has been approved.
- **R-05** — Local device loss.  Manual backups only protect data if the contractor actually creates and keeps copies outside the lost/damaged device.

# 12. Open design decisions

- Minimum Android version and test-device specifications remain to be chosen.
- Confirm whether a manual half-day amount may exceed the worker’s daily wage, and whether zero is permitted.
- Define how wage corrections after a completed settlement are represented (recommended: separate adjustment records).
- Confirm whether manual labor-cost posting operates by worker-period, by selected portion, or by entire week (recommended initial option: whole worker-period).
- Confirm whether contractor needs a separate Documents & Receipts gallery for standalone files beyond transaction-linked attachments.
- Confirm whether a recovery key / restore workflow should exist if PIN and fingerprint both become unavailable.
- Choose receipt photo limits/compression and a clear storage-space warning threshold.
- Agree a reference Android device for the proposed performance targets.

# 13. Approval and handoff

The stakeholder requirements collected to date are consolidated in this document. Implementation may begin with the approved core MVP modules, while the open design decisions in Section 12 must be resolved before their affected features are released.

| Review role | Name / signature | Date |
| --- | --- | --- |
| Stakeholder / Contractor |  |  |
| Developer / Requirements Analyst |  |  |
