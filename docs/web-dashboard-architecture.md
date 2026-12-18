# Web dashboard architecture

The web app lives in `apps/web` and uses Next.js App Router, TypeScript and Tailwind. The first milestone establishes the shell, design tokens and repository boundaries. It intentionally contains no real records, authentication, synchronization or cloud backend.

`src/lib/models.ts` contains initial types mapped to Android entities; monetary values use PKR minor units and future financial code must validate safe integer ranges. `src/lib/repository.ts` defines replaceable data and authentication interfaces; `demo-repository.ts` is an isolated empty provider. The provider is not persistent and does not access Android data. Business rules and persistent storage need to be implemented and tested in the relevant subsequent milestones, not inferred from the preview.

The Android Room database and platform-specific security remain separate. Do not put credentials in browser code or present a demo session as production security. Follow the screen inventory and SRS for subsequent milestones, including historical wage rates, one-time advance allocations and explicit labor posting.
