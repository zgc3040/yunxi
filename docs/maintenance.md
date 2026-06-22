# Maintenance Guide

## Module boundaries

- `backend`: Spring Boot API and integrations. Business writes belong in services and must declare a
  transaction when one operation changes more than one record.
- `MembershipService` owns membership state and feature entitlements; `QuotaService` owns token balances
  and quota audit logs.
- `ChatModelRouter` owns model selection and fallback. `ChatService` orchestrates the conversation flow
  and should not grow provider-routing rules.
- `frontend`: user-facing Vue application. Page orchestration belongs in composables; presentational
  dialogs and cards belong in `src/views/user`.
- `admin-frontend`: administrator Vue application. Keep API/state logic in `src/composables` and page
  styles beside their page instead of growing the global stylesheet.
- Element Plus components are resolved on demand by Vite. Do not restore global `app.use(ElementPlus)`
  or import the complete Element Plus stylesheet.
- `backend/src/main/resources/sql/migrations`: the only authoritative Flyway migration source.

## Configuration and secrets

- Never add passwords, API keys, callback secrets, tokens, database exports, or runtime media to Git.
- Browser authentication uses HttpOnly session cookies plus the readable `XSRF-TOKEN` double-submit
  cookie. Never restore browser Bearer tokens in localStorage or sessionStorage.
- `ADMIN_PASSWORD` is used only when bootstrapping the first administrator. Later credential changes
  are stored as BCrypt hashes in `sys_user`.
- Production startup must provide `DB_PASSWORD` and all enabled provider credentials through the
  deployment environment.

## Change checklist

1. Add or update a focused test for backend business logic.
2. Run `backend\\mvnw.cmd test`.
3. Run `npm.cmd run build` in both frontend projects.
4. Add database changes as a new Flyway migration; never edit a migration already deployed.
5. Confirm logs do not contain credentials, tokens, encryption keys, or signed download URLs.

## Deliberate exceptions

`WechatILinkDtos` mirrors the external iLink wire protocol and currently remains a single namespace of
nested DTOs. Splitting it without generated schema support would create broad import churn without
improving protocol safety. Pure protocol-independent behavior should still be extracted and tested, as
with `WechatILinkCrypto`.
