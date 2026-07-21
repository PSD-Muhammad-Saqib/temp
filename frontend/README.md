# Streaming Platform FE

Vite + React + TypeScript operator frontend for the streaming platform project.

## Requirements

- Node `20+`
- `pnpm`
- Backend running on `http://localhost:8080`

## Local Run

From:

`C:\Users\MuhammadSaqibSaifUrR\Documents\Netflix streaming platform\frontend`

Install dependencies:

```bash
pnpm install
```

Start the dev server:

```bash
pnpm dev
```

Open:

`http://localhost:4173`

## Build

```bash
pnpm build
```

Preview the production build locally:

```bash
pnpm preview
```

## Notes

- Default frontend port is `4173`
- Backend base URL defaults to `http://localhost:8080`
- Stored login is restored only after backend auth is revalidated
- For video playback, backend, Redis, LocalStack, Kafka, and FFmpeg should already be running and configured
