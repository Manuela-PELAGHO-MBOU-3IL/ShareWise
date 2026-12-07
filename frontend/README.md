# ShareWise frontend

Next.js 16 (App Router) + React 19 + Tailwind CSS 4.

- Pages live in `app/` (one folder = one route). Login and sign-up pages are in `app/(auth)`, invitation links in `app/invite`.
- The browser only calls the routes in `app/api/...` (BFF). They forward the request to the Spring Boot backend
  (`BACKEND_URL`, default `http://localhost:8080`) and add the session token stored in the HttpOnly cookie.
- `proxy.ts` sends visitors without a session to the login page.

```powershell
npm install
npm run dev     # http://localhost:3000 (the backend must be running)
npm run lint
npm run build
```

See the main [README](../README.md) for the whole project.
