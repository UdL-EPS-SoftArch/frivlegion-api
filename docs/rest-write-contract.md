# REST/HAL write contract — scores and game states

This document is the source of truth for the iframe bridge (`FRIVLEGION_SCORE`,
`FRIVLEGION_SAVE_STATE`, `FRIVLEGION_LOAD_STATE`). It describes the exact JSON
bodies and HAL URI rules accepted by the Spring Data REST backend for `/scores`
and `/gameStates`.

Base URL (local): `http://localhost:8080` — there is **no** `/api` prefix.

All writes require a JWT:

```http
Authorization: Bearer <JWT>
Content-Type: application/json
Accept: application/hal+json
```

## 1. URI rules

- Relations (`game`) must be sent as **full URIs**, e.g.
  `http://localhost:8080/games/snake`. Nested objects are not accepted.
- The server answers with `_links.<rel>.href` as an **absolute** URI, while the
  `uri` field of an entity is **relative** (`/games/snake`, `/scores/12`).
  For associations Spring Data REST points `_links.game` to the association
  resource (e.g. `http://localhost:8080/scores/12/game`); in the request body
  keep sending the game's own absolute self link
  (`http://localhost:8080/games/snake`).
- The owner (`player` on `Score`/`GameState`) is **READ_ONLY**: it is taken from
  the JWT, never from the body.
- `version`, `id`, `achievedAt`, `updatedAt`, `created` and `modified` are
  **server-managed**. Do not send them; if present they are ignored.
- `payload` in `GameState` is a **JSON string** (the JSON is serialized, not
  embedded as an object). It must parse as one well-formed JSON document and be
  at most 65535 characters; otherwise the API answers `400` (see section 4.1).

## 2. `POST /scores` — submit a score

Request body:

```json
{
  "scoreValue": 1500,
  "game": "http://localhost:8080/games/snake"
}
```

| Field        | Type    | In request | Notes                                  |
|--------------|---------|------------|----------------------------------------|
| `scoreValue` | int ≥ 0 | required   | Points achieved in the play.           |
| `game`       | URI     | required   | Absolute game self link (`.../games/{slug}`). |
| `player`     | URI     | forbidden  | READ_ONLY, taken from the JWT.         |
| `id`, `achievedAt`, `version` | — | forbidden | Server-managed.          |

Response: `201 Created`

```json
{
  "scoreValue": 1500,
  "achievedAt": "2026-12-02T17:40:00",
  "uri": "/scores/12",
  "_links": {
    "self":   { "href": "http://localhost:8080/scores/12" },
    "player": { "href": "http://localhost:8080/scores/12/player" },
    "game":   { "href": "http://localhost:8080/scores/12/game" }
  }
}
```

```bash
curl -X POST http://localhost:8080/scores \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "Accept: application/hal+json" \
  -d '{"scoreValue":1500,"game":"http://localhost:8080/games/snake"}'
```

## 3. `POST /gameStates` — save progress (first time)

Request body:

```json
{
  "game": "http://localhost:8080/games/snake",
  "payload": "{\"level\":3,\"score\":120}"
}
```

| Field     | Type   | In request | Notes                                          |
|-----------|--------|------------|------------------------------------------------|
| `game`    | URI    | required   | Absolute game self link (`.../games/{slug}`).  |
| `payload` | string | required   | Valid JSON serialized as a string (≤ 65535 chars). |
| `player`  | URI    | forbidden  | READ_ONLY, taken from the JWT.                 |
| `id`, `updatedAt`, `version` | — | forbidden | Server-managed.             |

A player can have only one state per game (`uq_game_state_player_game`). A
second `POST` for the same player/game returns `409`; use `PATCH`/`PUT` on the
existing `_links.self.href` instead.

Response: `201 Created`

```json
{
  "payload": "{\"level\":3,\"score\":120}",
  "updatedAt": "2026-12-02T17:40:00",
  "uri": "/gameStates/7",
  "_links": {
    "self":   { "href": "http://localhost:8080/gameStates/7" },
    "player": { "href": "http://localhost:8080/gameStates/7/player" },
    "game":   { "href": "http://localhost:8080/gameStates/7/game" }
  }
}
```

```bash
curl -X POST http://localhost:8080/gameStates \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "Accept: application/hal+json" \
  -d '{"game":"http://localhost:8080/games/snake","payload":"{\"level\":3}"}'
```

## 4. `PATCH /gameStates/{id}` — update progress

Address the state with the `_links.self.href` returned by
`GET /gameStates/search/findMine?gameId={slug}` (no numeric id lookup needed in
the frontend).

Request body:

```json
{
  "game": "http://localhost:8080/games/snake",
  "payload": "{\"level\":4,\"score\":180}"
}
```

| Field     | Type   | In request | Notes                                     |
|-----------|--------|------------|-------------------------------------------|
| `game`    | URI    | required   | Same absolute game self link.             |
| `payload` | string | required   | New valid JSON state, serialized as a string (≤ 65535 chars). |
| `player`  | URI    | forbidden  | READ_ONLY; the persisted owner is kept.   |
| `updatedAt`, `version` | — | forbidden | Server-managed.            |

Response: `200 OK` with the updated representation (same shape as `POST`). The
`player` link always points to the authenticated owner, even if the body tries
to send another `player`.

```bash
curl -X PATCH http://localhost:8080/gameStates/7 \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H "Accept: application/hal+json" \
  -d '{"game":"http://localhost:8080/games/snake","payload":"{\"level\":4}"}'
```

Sending `If-Match` is optional but recommended (see 4.2): without it the
update always wins, even over newer progress saved from another tab.

### 4.1 Invalid payload → `400`

A `payload` that is not valid JSON (e.g. `"level 3"` or `"{\"a\":1} x"`) or
is longer than 65535 characters is rejected on `POST`, `PATCH` and `PUT`, and
the stored state is left untouched:

```json
{
  "errors": [
    {
      "entity": "GameState",
      "property": "payload",
      "invalidValue": "level 3",
      "message": "must be a valid JSON document"
    }
  ]
}
```

The over-length message is `length must be between 0 and 65535`.

### 4.2 Concurrent saves (optimistic locking) → `409`

`version` stays server-managed and is **not** part of the JSON body. It is
published as the `ETag` response header of `GET /gameStates/{id}`, e.g.
`ETag: "0"`. The header is exposed through CORS,
so the frontend can read it.

To avoid overwriting newer progress, send it back in `If-Match`:

```bash
curl -X PATCH http://localhost:8080/gameStates/7 \
  -H "Authorization: Bearer $JWT" \
  -H "Content-Type: application/json" \
  -H 'If-Match: "0"' \
  -d '{"payload":"{\"level\":4}"}'
```

If another request (e.g. a second tab) saved the state in between, the ETag
no longer matches and the API answers `409 Conflict` without changing the
stored state:

```json
{ "message": "The resource was modified by another request; reload it and retry with its current ETag" }
```

The client should then `GET` the state again (new payload and ETag) and decide
whether to retry. Two writes that race past the ETag check are also caught by
JPA optimistic locking and answer the same `409`.

## 5. Read side used by the bridge

- `GET /gameStates/search/findMine?gameId={slug}` → `200` with
  `_links.self.href` when the player has a state, `404` otherwise.
- `GET /scores/search/findByGameIdOrderByScoreValueDesc?gameId={slug}` → HAL
  collection under `_embedded.scores`.

## 6. ALPS metadata

`GET /profile` lists the available profile links; `GET /profile/scores` and
`GET /profile/gameStates` expose the ALPS descriptors (`Accept:
application/alps+json`). Field semantics for the write contract are published
through `@Description` on `Score.game`, `Score.scoreValue`, `GameState.game`
and `GameState.payload`, and the read-only fields are reflected by
`@JsonProperty(access = READ_ONLY)`. Example from `/profile/scores`:

```json
{ "name": "game", "type": "SAFE",
  "doc": { "format": "TEXT", "value": "Absolute game URI, e.g. http://localhost:8080/games/snake." } }
```

## 7. Errors

| Status | When                                                        |
|--------|-------------------------------------------------------------|
| `400`  | Missing/invalid fields, unknown or nested relation encoding. |
| `401`  | Missing/invalid JWT.                                         |
| `403`  | Authenticated but not the owner (id-addressed reads/writes). |
| `404`  | State not found or hidden from the current player.           |
| `409`  | A state for this player/game already exists (`POST`).        |

Executable examples live in
`src/test/resources/features/RestWriteContract.feature`.
