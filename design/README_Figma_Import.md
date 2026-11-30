# Khaata — Figma Starter Screens

These 8 mobile designs are editable SVG vectors sized **393 × 852 px**. Drag the SVG files into a Figma canvas to import and regroup them as phone screens. Text is encoded as SVG text elements; if a missing font is substituted, use **Inter** in Figma.

## Screens
1. Dashboard — project and financial summary, actions
2. Projects — project search, list, progress
3. Project Detail — construction stages, financial snapshot, receipts access
4. Attendance — Present / Half-day / Absent by day
5. Weekly Wages — **Thursday 00:00 to next Thursday 00:00 exclusive**, auto-advance deductions
6. Record Payment — contractor-selected payment amount and date
7. Add Expense — receipt image from camera or gallery
8. Receipts and Bills — project-specific documents

## Design system
- Canvas 393 × 852 (Android)
- Font: Inter (or Figma font substitute)
- Background: #F7F9F7
- Primary text: #162C25
- Deep green: #153C2F
- Action green: #17664F
- Pale green: #E8F4EC
- Borders: #E4EAE6
- Muted labels: #73857B
- Accent amber: #D58A33
- Radius: 12–18 px
- Spacing: 8-point system with 22 px mobile gutters

## Prototype flow
Dashboard → Projects → Project details → Attendance → Weekly wages → Record payment
Project details → Add expense → Receipts & bills

## Important implementation notes
- These are **visual concepts**, not a connected Figma document or functioning prototype. Controls are illustrative.
- Receipts and bills are scoped to an individual project, and can be attached to expense records.
- Weekly wages are calculated Thursday through Wednesday inclusive; actual payment dates are flexible.
- Use auto layout and reusable Figma components when converting screens into a production design system.
- Values and project names are fictitious demo content.
