# SiteOS UI screen inventory

Phase 1 audit of the current Android source, including the working-tree changes present on 18 December 2026. This is an inventory of implemented UI and code-observable behavior, not a claim that every requirement has been implemented or device-tested. Nested forms and dialogs are listed separately even where they share a navigation route. No UI or application code was changed for this audit.

## App shell and navigation

`KhaataRoot`, `KhaataShell`, `Destination`, and `MainActivity` provide a protected navigation graph. Until PIN or supported biometric authentication succeeds, only the lock flow is composed. The shell contains SiteOS branding, a Settings button, a decorative construction backdrop, and bottom navigation for Home, Projects, Workers, and Reports. These tabs preserve and restore navigation state; Home pops back to the start destination. Attendance, Wages, Finance, Backup, and Settings are additional registered routes. Normal Android Back navigation and the activity's lock-on-exit callback are part of the existing behavior.

| Shell state / component | Purpose and components | Actions / destination | Important behavior and states |
| --- | --- | --- | --- |
| Loading | Centered progress indicator while foundation storage initializes. | None. | Only Ready permits bottom-tab navigation. |
| Storage error | Storage error message and retry button. | Retry initialization. | Protected records remain unavailable while initialization fails. |
| Ready | Header, settings icon, bottom bar and active destination. | Home, Projects, Workers, Reports; Settings icon. | Home quick actions open Attendance, Finance, and Wages; project cards request a project detail state inside Projects. |
| Background-operation banner | Backup status/message and finance-draft reminder shown above destination content when applicable. | Dismiss backup message; Resume opens Finance. | Backup may continue outside its route; finance entry can be resumed without discarding the draft. Biometric enable/disable controls also appear above Backup when available. |
| Backup route reachability | Backup is registered and its screen is implemented. | No active entry point to Backup was found in the currently composed screens; the HomePlaceholder containing a Backup link is unused. | Verify on a device before changing navigation; preserve the existing route and operations during redesign. |

## Dashboard

### Home (`home`)

- **Purpose / components:** Date and greeting; total project spend card with active sites, worker count and receivable; unposted-labor notice; three quick-action tiles; project cards with status/progress; expandable financial overview table. Shared shell supplies navigation and Settings.
- **Actions / navigation:** Attendance → Attendance; Add expense → Finance (project selection precedes entry); Weekly wages → Wages; View all → Projects; project card → Projects detail for that project; show/hide financial overview.
- **Business behavior:** DashboardCalculator combines active project, posted expense/labor, client payment, attendance and worker cash information. The overview includes total costs, posted labor, other expenses, client payments and balances, budget, profit, worker balances and credits. Unposted labor produces a notice; arithmetic overflow or unavailable totals is handled rather than silently changing a figure.
- **States:** No active projects; finance/calculation error; unset or oversized values; unposted-labor warning. The shell's storage loading/error applies above this screen.

## Projects

### Projects list (`projects`)

- **Purpose / components:** Search, Current/Archived filter chips, Add project button, project cards with initial, location, status and delete icon.
- **Actions / navigation:** Search by project name, location or client; switch filters; Add project opens the nested form; tap a card for detail; delete opens confirmation. Bottom tabs and Settings remain available.
- **Business behavior:** Current and archived records remain separated by the filter. Project deletion is rejected for records with linked records or photos.
- **States:** Empty filtered list, error and success messages, saving-disabled deletion. Delete confirmation warns that the action cannot be undone and linked records/photos prevent deletion.

### Project detail and photos (nested Projects state)

- **Purpose / components:** Project status, overview, client, finance, timeline, description/notes and project-photo sections; photos use sampled local thumbnails.
- **Actions / navigation:** Edit opens the project form; Back returns to list; Archive appears for completed projects; Add photo opens Android's image picker; each photo has delete confirmation.
- **Business behavior:** Expense budget and contract value are independent. Only completed projects expose Archive here; archived records remain historical. Photo actions attach files to their owning project.
- **States:** Optional sections omitted when empty; unavailable photo message; save/delete errors and disabled controls while saving. Photo delete dialog confirms irreversible deletion.

### Add/edit project (nested Projects form)

- **Purpose / components:** Fields for name, location, client/contact, budget, contract, dates, description, notes and completion; stage and status radio choices.
- **Actions / navigation:** Save persists and returns to list/detail as applicable; Cancel returns without saving.
- **Business behavior:** Name required; dates are validated; amounts are parsed as money; completion must be 0–100; archived status is retained and archive is a separate action. Form values are saveable across recreation.
- **States:** Inline validation, overflow and repository error messages; Save/Cancel disabled while saving.

## Workers

### Worker list and profile editing (`workers`)

- **Purpose / components:** Worker cards display name, skill, daily wage, project and archived state. The existing worker profile is represented by the card plus the edit dialog; there is no separate worker-detail navigation route.
- **Actions / navigation:** Add worker opens the dialog; tapping a card opens it for editing; dialog Save or Cancel. Dialog includes archive toggle and single project assignment or unassigned choice.
- **Business behavior:** A worker has a daily rate and at most one active project assignment. Editing and archiving use the existing worker repository and assignment rules; historical wage/rate behavior is not a visual concern to rewrite.
- **States:** No workers; validation/repository error and success message; disabled Save/Cancel while saving. Assignment choices and archive state are visible in the dialog.

### Add/edit worker dialog

- **Components:** Name, phone, trade/skill, daily rate, archive control for an existing worker, and radio-style project assignment.
- **Actions:** Save or Cancel; select unassigned or one project.
- **States / logic:** Input and save validation are shown in the dialog; operations are gated while saving. Assignment conflict and wage validations come from the existing view model/repository.

## Attendance

### Daily attendance roster (`attendance`)

- **Purpose / components:** Editable date, project radio list, roster cards with worker name and Present/Absent controls, existing half-day record text, Save Attendance.
- **Actions / navigation:** Choose date/project; mark Present or Absent; save changes. If settled wages are affected, review and confirm or cancel in a dialog. Return through the shell/back navigation.
- **Business behavior:** Roster filters by assignment and existing entries for the selected project/date. Edits to settled attendance require explicit review and create wage adjustments while preserving payment facts. Existing half-day records can be displayed; this roster does not expose a half-day entry action.
- **States:** No projects, no workers assigned on date, validation/error and success messages, saving spinner and disabled actions; Save disabled without changes. Settled-attendance dialog lists affected workers and before/after status, with inline error and busy gating.

## Wages and worker cash

### Weekly wage review (`wages`)

- **Purpose / components:** Date, project and worker selectors; weekly summary with period, settled status, attendance counts, gross, allocations, balance/credit and outstanding advance; correction records; cash history cards.
- **Actions / navigation:** Select date/project/worker; Settle week; Record advance or payment; allocate an unallocated wage payment. These open dialogs within the route.
- **Business behavior:** Thursday-to-next-Thursday exclusive periods; existing earned wages, advance allocation, settlement, payment allocation, corrections and balance/credit calculations must remain unchanged. Unsettled summary explicitly says advances have not yet been applied.
- **States:** Invalid date/calculation error; unsettled/settled states; corrections shown when present; repository errors; actions gated during saving. Project/worker selection lists and cash history can be empty without a separate empty message.

### Settlement confirmation

- **Components / actions:** Confirmation explains application of outstanding project advances and future attendance review; Settle or Cancel.
- **Logic / states:** Existing settlement transaction and one-time advance allocation must remain intact; errors shown inline, buttons gated while saving.

### Record worker cash dialog

- **Components / actions:** Advance or Wage payment choice, payment date, amount; Save or Cancel.
- **Logic / states:** Custom date and partial amount use the existing ledger and validation; errors inline; busy state disables dismissal/actions.

### Allocate wage payment dialog

- **Components / actions:** Unallocated amount input and selected wage-week context; Allocate or Cancel.
- **Logic / states:** Existing allocation limits and chosen week are enforced by the view model; inline errors and saving gate.

## Expenses, client payments and receipts

### Expenses & payments (`finance`)

- **Purpose / components:** Project selector, Add expense and Record client payment actions, client balance, date/type filters, transaction register, receipt controls, labor costs and posting history.
- **Actions / navigation:** Select project; filter All/Expense/Client payment and date range; add/edit transaction; view receipt; review/post labor cost through confirmation. Shell may offer Resume when a draft exists outside Finance.
- **Business behavior:** Client balance derives from contract value minus received client payments. Labor is posted only by explicit user action; wage cash payments and advances do not automatically add project costs. Transactions, photos and postings stay project-linked.
- **States:** Invalid date range; no matching transactions; labor calculation failure or no unposted labor; finance errors; save-in-progress disables relevant actions. No dedicated no-project message is currently shown in this selector.

### Add/edit expense and client payment dialog

- **Components:** Amount, date, category for expense or installment/reference for client payment, description/notes, existing/new receipt list, camera and file/gallery buttons.
- **Actions / navigation:** Save, Cancel, take photo, choose photo, view/remove an existing receipt, remove a newly selected photo. Android camera and content picker are external system surfaces.
- **Logic / states:** Existing draft/update/save and validation behavior is held by FinanceViewModel; linked photo changes are applied with the transaction. Draft values survive route changes via the shared view model. Inline errors and saving gate apply.

### Receipt viewer and labor posting confirmation

- **Receipt dialog:** Displays sampled local photo or “Photo unavailable”; Close. Accessible from register and transaction editor.
- **Posting dialog:** Displays worker, exclusive-end wage period and unposted amount; Post or Cancel. Existing posting rules and duplicate protection remain in the repository/view model.

## Reports

### Report builder, preview and export (`reports`)

- **Purpose / components:** Project selection; Attendance, Weekly wages, Expenses or Project summary choice; Today/This week/This month presets and custom From/To dates for period-based reports; textual report preview.
- **Actions / navigation:** Select project/type/date range; Save PDF invokes Android document picker; Share PDF generates a local PDF and opens Android share sheet. Project summary does not show period fields.
- **Business behavior:** Reports use local records and existing calculations; weeks are Thursday–Wednesday, and wage report selects overlapping weeks. Expense report includes posted labor; project summary distinguishes contract, budget, posted costs, client balance, profit and labor-posting differences. Existing generated report title/filename still uses the historical Khaata name.
- **States:** No projects; invalid range; no attendance/wage/expense records in selected period; calculation/repository/export/share errors; actions disabled during export or source errors. No separate success confirmation is shown after save/share.

## Settings and access management

### Settings (`settings`)

- **Purpose / components:** Owner details, staff access and security sections; owner and staff forms are inline expanded states.
- **Actions / navigation:** Edit details → Save details/Cancel; Add staff → enter name, PIN and confirmation → Add staff/Cancel; Remove staff → confirmation; Change PIN → lock flow; Lock app → lock flow; enable/disable biometric access when supported.
- **Business behavior:** Staff PINs grant full access and stay on device, outside backups. PINs must satisfy existing policy and be unique; sensitive PIN entry is cleared after submission/cancellation. Biometric setup requires the current authorized session and supported Android hardware.
- **States:** No staff; missing owner values show Not set; owner loading disables editing; success/error messages; saving gates; biometric availability/configuration and feedback. Removal confirmation explains that the staff PIN will stop unlocking the app.

## Backup and restore

### Backup & restore (`backup`, registered but no active entry point found)

- **Purpose / components:** Manual backup and restore cards, unencrypted backup warning, progress and result message.
- **Actions / navigation:** Create backup → unencrypted-export confirmation → system save-document picker; Restore backup → replacement confirmation → system open-document picker; Dismiss message. Backup-screen shell may expose biometric setup/disable.
- **Business behavior:** Manual local backup includes records and linked photos; export is unencrypted; restore validates before replacing records and keeps the current app PIN. Staff PINs are excluded. Ongoing operations can continue while navigating away.
- **States:** Busy spinner and “Please wait”; success/error with dismiss; controls disabled while busy; cancellation of system picker leaves existing data in place.

## Authentication and security

### PIN setup, confirmation, unlock and PIN change (outside navigation graph)

- **Purpose / components:** SiteOS name/tagline, mode-specific title/instructions, PIN indicator, numeric keypad, delete digit, main submit button and recovery note. Modes include Loading, Create, Confirm, Unlock, Unlocked and StorageError.
- **Actions / navigation:** Enter digits, delete, Continue/Save PIN/Unlock, choose a different PIN on confirmation; Retry on storage error. Settings Change PIN first verifies the current PIN, then creates/confirms a new PIN. Successful unlock enters Home/protected graph.
- **Business behavior:** Existing PIN policy, legacy PIN unlock, retry delay, secret clearing, session generation guards and secure repository remain intact. Android Back handling and lock session behavior must not be weakened.
- **States:** Loading spinner; storage failure/retry; too-short, mismatch, incorrect and already-used PIN messages; checking and retry countdown; controls disabled during busy/delay. PIN digits are not displayed or saved in UI state.

### Biometric authentication and PIN recovery

- **Purpose / components:** Conditional Unlock with biometrics and Reset PIN with biometrics actions; Android system biometric prompt and feedback.
- **Actions / navigation:** Authenticate to unlock or enter PIN creation after successful recovery; use PIN if biometrics fail or are unavailable.
- **Logic / states:** Only available where configured and supported; session token checks prevent stale prompts authorizing another session. Error feedback is shown; biometric reset path must preserve the existing security checks.

## Shared UI and system surfaces

- **Design system:** `KhaataTheme`, `Color.kt`, `Type.kt`, and `KhaataComponents.kt` define Material colors, typography/shapes, page headers, primary/secondary buttons, status badges, section cards, information rows, form/search fields, choice rows, and reusable delete controls/dialogs. Several screens also use direct Material controls and their own cards/dialogs.
- **Decorative background:** `ConstructionBackdrop` supplies the existing animated building/crane/truck artwork in the shell and lock screen. It has no data or input action. The redesign brief proposes removing large decorative illustrations; retain functionality while making that later visual decision.
- **External Android UI:** image picker for project/receipt photos, camera capture, document create/open for backup and PDF, Android share sheet, and system biometric prompt. Preserve launcher contracts, URI/file-provider permissions and cancellation behavior.
- **Bottom sheets / dropdowns:** No dedicated modal bottom sheet or dropdown implementation was found in the current screen files. Choice lists, inline forms, Material dialogs, and Android system pickers are used instead.
- **Accessibility / input:** Existing labels, test tags, accessible delete descriptions, selection semantics and PIN count semantics should be retained. Forms and most screens scroll vertically; device-size, large-text and screen-reader behavior need runtime verification.

## Review findings and boundaries

1. Backup is implemented and registered but no currently composed control navigating to it was found. Do not silently assume it is reachable; any navigation correction needs explicit review within the redesign scope.
2. The active attendance UI marks Present/Absent and displays existing Half-day entries, but offers no Half-day entry control. A worker has no separate profile route; project/detail and form states are nested under the Projects route. Do not treat SRS aspirations as existing actions.
3. Generated PDFs still identify themselves as Khaata despite the visible SiteOS rename. Report this for review; changing report contents is outside this audit.
4. This inventory is based on source inspection. Device validation of every action, state, biometric capability, Android picker and narrow-screen layout remains outstanding. Existing changes in the working tree predate this audit and were not altered.

## Web adaptation boundary

The Android camera and document pickers, share sheet, app PIN, biometric unlock, Android private storage and Android backup format are platform-specific; they are not web authentication or web backup implementations. Browser file selection and export require separately designed web flows. The SRS requires manual half-day entry even though the current Android roster only displays existing half-days. No materials tracking or automatic reminders are in scope. See docs/requirements.md for all data fields, calculations and acceptance criteria. Android data remains independent until a backend and synchronization are developed.

