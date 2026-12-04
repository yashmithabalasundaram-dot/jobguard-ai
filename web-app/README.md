# JobGuard AI — Web Application (`web-app/`)

React + Vite + TypeScript web frontend sharing the existing **PHP 8 REST APIs** (`backend/api/`) and **MySQL** (`jobguard_ai` on port `3307`) with the JobGuard AI Android application.

## Architecture
- **Frontend:** React 18, Vite 5, TypeScript, Tailwind CSS, React Router DOM, Axios, Lucide React
- **Backend:** Existing Apache + PHP 8 REST API (`http://127.0.0.1/jobguard_ai/backend/api/`)
- **Database:** Shared MySQL (`jobguard_ai`)

## Running Locally
```bash
npm install
npm run dev
```
Open: `http://localhost:5173`

## Production Build
```bash
npm run build
```
