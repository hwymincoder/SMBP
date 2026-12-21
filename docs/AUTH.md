# Authentication — JWT + JWKS (SNM-111)

`user-service` is the only service that issues tokens. Every other service verifies access tokens **locally** with the public key published at the JWKS endpoint, so no service calls `user-service` on every request.

## Tokens

| | Access token | Refresh token |
|---|---|---|
| Format | JWT, `RS256`, header has `kid` and `typ: JWT` | 32 random bytes, base64url, carries no data |
| Lifetime | 15 minutes | 30 days, **single use** (rotation) |
| Stored by user-service | No (stateless) | SHA-256 hash only, table `refresh_token` |
| Sent as | `Authorization: Bearer <token>` | JSON body of `/api/v1/auth/refresh` and `/api/v1/auth/logout` |

Access token claims:

| Claim | Value |
|---|---|
| `iss` | `smbp-user-service` |
| `sub` | user id (UUID) — the caller's identity |
| `user_type` | `NEW` (no friends yet → feed shows the system feed) or `EXISTING` (has at least one friend → friends feed) |
| `iat`, `exp`, `jti` | issued at, expiry, unique id |

## How another service verifies a token

1. Fetch the public keys from `GET http://<user-service>/.well-known/jwks.json` (direct call, not through the gateway; cache them).
2. Pick the key whose `kid` matches the token header; if none matches, fetch the JWKS again (the key changed).
3. Accept the token only if: `alg` is `RS256`, the signature is valid, `iss` is `smbp-user-service`, and `exp` is in the future.
4. Use `sub` as the user id. Never trust a user id sent in the request body.

With Spring this is `spring-boot-starter-oauth2-resource-server` and
`spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8001/.well-known/jwks.json`.

## Endpoints (user-service, behind the gateway routes `/api/v1/auth/**` and `/api/v1/users/**`)

| Method | Path | Auth | Result |
|---|---|---|---|
| POST | `/api/v1/auth/register` | — | 201 `{userId}` · 409 `EMAIL_ALREADY_USED` |
| POST | `/api/v1/auth/verify-email` | — | 204 · 400 `OTP_INVALID` / `OTP_EXPIRED` · 409 `EMAIL_ALREADY_VERIFIED` · 429 `TOO_MANY_ATTEMPTS` |
| POST | `/api/v1/auth/resend-otp` | — | 202 always |
| POST | `/api/v1/auth/login` | — | 200 tokens · 401 `INVALID_CREDENTIALS` · 403 `EMAIL_NOT_VERIFIED` / `ACCOUNT_DISABLED` |
| POST | `/api/v1/auth/refresh` | refresh token | 200 new tokens · 401 `REFRESH_TOKEN_INVALID` |
| POST | `/api/v1/auth/logout` | refresh token | 204 always |
| POST | `/api/v1/auth/forgot-password` | — | 202 always |
| POST | `/api/v1/auth/reset-password` | OTP | 204 · same OTP errors as verify-email |
| GET | `/api/v1/users/me` | Bearer | 200 own profile (with email) |
| PUT | `/api/v1/users/me/profile` | Bearer | 200 updated profile |
| POST | `/api/v1/users/me/avatar` | Bearer | 200 profile with the new `avatarUrl` (multipart `file`, stored in MinIO) |
| POST | `/api/v1/users/profiles` | Bearer | 200 `{profiles}` for up to 100 `userIds` |
| GET | `/api/v1/users/{userId}` | Bearer | 200 public profile · 404 `USER_NOT_FOUND` |
| GET | `/api/v1/users/search?q=&cursor=&limit=` | Bearer | 200 `{items, nextCursor}` of public profiles |
| GET | `/.well-known/jwks.json` | — | public signing keys |

Token response: `{accessToken, tokenType: "Bearer", expiresIn: 900, refreshToken}`. Missing/invalid access token → 401 `UNAUTHORIZED`.

## Rules worth knowing

- **Refresh rotation.** Each refresh token works once; `/api/v1/auth/refresh` revokes it and returns a new pair. Presenting an already-revoked token means it leaked, so **every session of that user is revoked** and they must log in again.
- **Logout** revokes the refresh token only. The access token stays valid until it expires (at most 15 minutes) — the trade-off of stateless JWT.
- **Password reset** (`forgot-password` → OTP email → `reset-password`) revokes every session of the user.
- OTPs: 6 digits, 5 minutes, 5 attempts, 60 s resend cooldown, separate per purpose (a verification code cannot reset a password). Reset emails go through `user.passwordreset.requested.v1` → notification-service.

## Known limits

- `user_type` changes to `EXISTING` when user-service consumes `friend.friendship.created.v1` (both users). An access token issued before that still says `NEW` until it is refreshed (at most 15 minutes).
- Signing key: set `jwt.signing-key-pem` (env `JWT_SIGNING_KEY_PEM`, RSA private key in PKCS#8 PEM, at least 2048 bits) to give every instance the same key; the `kid` is the key's RFC 7638 thumbprint, so it is identical on every instance and changes automatically when the key is rotated. On Kubernetes the key comes from AWS SSM `/smbp/jwt-signing-key` through External Secrets. Left empty (local runs), a temporary key is generated at startup: a restart then invalidates outstanding access tokens, which is only acceptable with a single instance.
- Both the gateway and each service validate tokens against the JWKS: the gateway rejects bad tokens early, the service still checks them for direct calls.
