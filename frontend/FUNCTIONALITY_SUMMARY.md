# Parcflow Frontend — Functionality Summary

This document summarizes the main features, routes, services and integration points of the Parcflow frontend application.

## Overview
- Purpose: inventory/asset management and request/approval workflows across different roles (Admin, Gestionnaire, Demandeur, Correspondant, Prestataire, Agent_Securite, Admin_stock).
- Architecture: Angular standalone components with route-based lazy loading, REST API backend (environment.apiUrl), STOMP WebSocket (environment.wsUrl).

## Authentication & Security
- Login flow and token management: handled by `AuthService` (token storage, refresh, inactivity logout, expiration warnings).
- HTTP interceptors add Authorization headers for API calls.
- Route protection via `AuthGuard` which checks `roles` and optional `miniRoles` in route data.

## Real-time
- Single global WebSocket (STOMP) connection created at app startup (`AppComponent` calls `WsService.connect()`).
- Components subscribe to topics via `WsService.listen(topic)` for live updates (stocks, lists, tickets, etc.).

## Routes & Role Areas (high level)
- `auth/login` — public login.
- `admin` (role: `Admin`) — stats, utilisateurs, referentiels, catalogues, stocks.
- `admin-stock` (role: `Admin_stock`) — stock-focused admin area.
- `demandeur` (role: `Demandeur`) — stats, my tickets.
- `gestionnaire` (role: `Gestionnaire_parc`) — stats, tickets, commandes, recuperations, materiels, plus approval routes `bons-sortie/niv1` and `bons-sortie/niv2` with `miniRoles` checks.
- `correspondant` (role: `Correspondant_informatique`) — prepare/receive commandes & recuperations, materiels.
- `prestataire` (role: `Prestataire`) — commandes and recuperations receiving.
- `agent-securite` (role: `Agent_Securite`) — stats and bons-sortie source/destination.

See route definitions in `src/app/app.routes.ts`.

## Main Functional Features
- Authentication and session lifecycle (login, refresh token, inactivity logout).
- User management: list and manage users.
- Reference data (referentiels): models, material types, fournisseurs.
- Catalogues: catalogs of items used by other flows.
- Stock management: view and manage stock quantities and locations.
- Commandes: create, prepare, receive, process orders.
- Recuperations: prepare and receive returned items.
- Bons de sortie (multi-level approvals): multi-step approval workflow for asset release.
- Materiels & models: manage inventory items and models.
- Tickets: request/issue tracking for demandeurs and gestionnaires.
- Sites: site metadata used across features.
- Real-time updates via WebSocket for live UIs.

## Key Services (where to look)
- `src/app/core/services/auth.service.ts` — authentication, token timers, inactivity handling.
- `src/app/core/guards/auth.guard.ts` — route guard (roles and miniRoles).
- `src/app/core/interceptors/auth.interceptor.ts` and `src/app/core/interceptors/jwt.interceptor.ts` — HTTP header handling.
- `src/app/features/websocket/ws.service.ts` — STOMP client and topic listening.
- Feature services under `src/app/features/*` (commandes, recuperations, stocks, materiels, tickets, fournisseurs, utilisateurs, sites, bons-sortie, modeles, type-materiels).

## UI & Components
- Role-based layout components exist (e.g., `admin-layout`, `gestionnaire-layout`, `correspondant-layout`, etc.) that provide sidebar/topbar and route outlets.
- Pages are lazy-loaded single-file components mapped in routes.
- PrimeNG toast is used for notifications (`ToastModule` in `AppComponent`).

## Developer Notes
- Environment values: `src/environments/environment.ts` and `environment.prod.ts` — ensure `apiUrl` and `wsUrl` are set correctly for backend and STOMP broker.
- WebSocket library: `@stomp/stompjs` — backend must support STOMP frames at the configured `wsUrl`.
- Interceptors: review which interceptor(s) are registered at runtime to avoid duplicate header injection.
- Role strings and miniRole names are defined inline in route `data`; keep backend role values aligned.

## How to run (dev)
1. Install dependencies: `npm install` (project root).
2. Start dev server: `ng serve`.
3. Ensure backend API and STOMP broker are reachable; set `apiUrl` and `wsUrl` in `src/environments/environment.ts`.

## Where I looked
- Main routes: `src/app/app.routes.ts`
- Auth: `src/app/core/services/auth.service.ts`
- Guard: `src/app/core/guards/auth.guard.ts`
- WS: `src/app/features/websocket/ws.service.ts`
- App startup: `src/app/app.component.ts`

---
If you want this summary added to the repository root as a different name or placed under `docs/`, tell me the preferred path and I'll move it.
