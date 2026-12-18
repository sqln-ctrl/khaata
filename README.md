# SiteOS

The Android application is in `app/`. The web foundation is in `apps/web/`.

To run the web preview, install Node.js, then:

```sh
cd apps/web
npm install
npm run dev
```

Open http://localhost:3000. Run `npm run lint`, `npm run typecheck`, and `npm run build` for verification. The preview does not connect to Android or store business records. See [the architecture](docs/web-dashboard-architecture.md) and [screen inventory](docs/web-dashboard-screen-inventory.md) for scope and future work.
