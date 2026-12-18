# LibraFlow frontend

React, TypeScript, Vite, Tailwind CSS 4, and Lucide icons.

## Backend integration

The frontend sends same-origin `/api` requests. In local Vite development, those requests proxy to `http://localhost:8080`. In Docker, Nginx forwards them to the `api-gateway` Compose service.

Connected API features:

- Live book catalogue search and pagination (`GET /api/books`)
- Add a book (`POST /api/books`)
- Login, registration, and account session (`/api/auth/**`, `GET /api/users/me`)
- Authenticated borrowing requests, member history, admin circulation list, returns, and circulation statistics (`/api/borrowings/**`)
- Admin user directory, account creation, and user statistics (`/api/users/**`)
- Reservations with pickup location, queue state, cancellation, and staff readiness updates (`/api/reservations/**`)
- Per-account borrowing and return notifications with unread/read state (`/api/notifications/**`)
- Dashboard totals and date-ranged network circulation reports (`/api/books/stats`, `/api/users/stats`, `/api/reports/circulation`)

Branch-level inventory, branch-level reports, notification preferences, and other settings remain presentation-only because the backend has no branch or preference domain model. Admin-only APIs require an `ADMIN` account; see the root README for optional first-admin bootstrap configuration.

## Run locally

Start the backend with Docker Compose from the repository root, then run:

```sh
npm ci
npm run dev
```

Open the local URL printed by Vite (normally `http://localhost:5173`). To build for production, run `npm run build`.

## Run with Docker Compose

From the repository root:

```sh
docker compose up --build -d
```

Open `http://localhost:5173`.
