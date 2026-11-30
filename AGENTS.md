
# Khaata Development Instructions

## Project
Khaata is an offline-first Android application for a construction contractor.

## Tech Stack
- Kotlin
- Jetpack Compose
- MVVM + Repository architecture
- Room database (SQLite)
- Navigation Compose
- Android Biometric API

## References
- Read docs/requirements.md before implementation.
- Use design/figma-screens/ as UI references.
- Figma: https://www.figma.com/design/ITVp4HbOxivYEBvgwXDeEb

## Development Rules
1. Follow the SRS requirements.
2. Implement one milestone at a time.
3. Use clean, modular Kotlin code.
4. Keep business logic out of Composables.
5. Use Room for persistent business records.
6. All core features must work offline.
7. Do not implement building material tracking.
8. Do not implement automatic payment reminders.
9. Do not invent business rules.
10. Run relevant tests after each milestone.
11. Explain changes and errors clearly.

## Important Business Rules
- Workers have daily wage rates.
- Wage periods start Thursday at 00:00 and end at the next Thursday at 00:00, exclusive.
- Half-day wages are entered manually.
- Advances are deducted once at the next weekly settlement.
- Contractors can make partial payments on custom dates.
- A worker can have one active project assignment.
- Labor expenses are posted when the contractor chooses.
- Receipt and bill photos belong to their project records.

## Milestones
M01: Project setup and architecture
M02: Project management
M03: Worker management
M04: Attendance
M05: Weekly wages and payments
M06: Backup and restore
M07: Expenses and client payments
M08: Dashboard
M09: Reports and security
M10: Testing and release
