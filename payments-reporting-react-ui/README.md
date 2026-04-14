# Payments Reporting React UI

## Run
```bash
npm install
cp .env.example .env
npm run dev
```

UI runs at http://localhost:3000.

Leave `VITE_API_BASE_URL` blank in local development so Vite proxies `/auth` and `/api` requests to the local gateway at `http://localhost:8080` and avoids browser CORS issues.
