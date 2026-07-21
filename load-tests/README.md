# Load Tests

This folder contains `k6` scripts for validating moderate concurrent load against the streaming platform backend.

## Install k6

On Windows:

```powershell
winget install k6.k6
```

## Backend Assumptions

- Backend is running on `http://localhost:8080`
- At least one movie is already in `READY` state
- You know the `movieId` of a ready movie

## Environment Variables

Set these before running tests when needed:

```powershell
$env:BASE_URL="http://localhost:8080"
$env:MOVIE_ID="PUT_READY_MOVIE_ID_HERE"
```

Defaults:

- `BASE_URL` defaults to `http://localhost:8080`
- `MOVIE_ID` has no default and is required for stream-focused tests

## Scripts

### 1. Browse Traffic

Simulates many users listing movies repeatedly.

```powershell
k6 run .\load-tests\browse-movies.js
```

### 2. Stream Session Traffic

Simulates many users initializing playback sessions.

```powershell
k6 run .\load-tests\stream-session.js
```

### 3. HLS Playback Traffic

Simulates many viewers repeatedly requesting:

- master playlist
- variant playlist
- several HLS segments

```powershell
k6 run .\load-tests\hls-playback.js
```

### 4. Mixed Demo Load

Simulates:

- browse traffic
- stream session creation
- repeated HLS playback requests

```powershell
k6 run .\load-tests\mixed-demo-load.js
```

## Recommended Test Order

1. Run `browse-movies.js`
2. Run `stream-session.js`
3. Run `hls-playback.js`
4. Run `mixed-demo-load.js`

## What To Watch

While tests run, monitor:

- backend CPU
- backend memory
- request latency
- Redis activity
- SQL Server connections
- app logs for 5xx or timeout errors

## Practical Goal

For this project, the realistic demo goal is:

- moderate concurrent traffic
- stable playback behavior
- no app crash
- no large spike in 5xx responses

This is a validation pack for the portfolio/demo target, not a production certification suite.
