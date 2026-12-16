# ShowTalk Backend

Spring Boot REST API for discussing TV programs. This checkout includes
authentication, program management, comments, likes, and basic admin user
management. Real-time comment updates and polls are implemented using WebSocket.

## What is implemented

- Registration and login with BCrypt password hashing and signed JWT access tokens.
- Current-user profile endpoint that returns a response DTO without password data.
- Program creation, reading, updating, and deletion. Program titles are unique.
- Public program pagination and filtering by `UPCOMING`, `LIVE`, or `ARCHIVED`.
- Moderator-only program writes; only the assigned moderator can update or delete
  a program.
- Comments up to 300 characters. New comments can only be posted to live programs.
- Paged comments with author details, like count, and `likedByMe`.
- Comment deletion by the author or the program's moderator.
- A like/unlike toggle for the authenticated user.
- Admin-only paged user listing and promotion of users to moderator. 
- Real-time comment creation, deletion, and like-count updates using WebSocket and STOMP.
- Polls on live programs: moderators create polls with 2-4 options. Polls close manually by the program's moderator or automatically when `closesAt`
  passes (checked every 30 seconds). 
- Authenticated users can vote on live polls only once.
- Real-time poll creation, close and voted events over WebSocket.
- PostgreSQL schema and seed data managed by Flyway, validation, CORS, service
  logging, and Swagger UI.

Bad-word filtering is handled by the frontend according to the current project
notes; the backend does not enforce it for direct API callers. See
[Handover v2](docs/handover.md) for current known issues and validation status.

## Run locally

Requires Java 21, Docker with Compose, and Git. The project includes a Maven
wrapper.

Create a `.env` file in the project root:

```dotenv
POSTGRES_USER=showtalk_user
POSTGRES_PASSWORD=replace-with-a-local-password
```

Use unquoted values. Keep `.env` and generated private keys out of Git.

The Compose file currently stores database data at
`/Users/jori/myVolume/postgres_data`, so adjust that mount on another computer.
The service currently does not use its declared named volume.

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The API runs at `http://localhost:8080`; PostgreSQL listens on `5432` and uses
the `showtalk` database. Local JWT keys are generated in `.local-keys` if they
are missing.

Flyway applies `V1__init.sql`, `V2__seed_data.sql`, `V3__create_admin.sql`, `V4__create_poll.sql` and `V5__seed_polls.sql`
to a fresh database. V2 seeds a moderator, two viewers, three programs,
comments, and likes. Program times are relative to when the migration runs and
are not refreshed on later starts. V3 seeds an admin with a fixed demo
credential; do not use that bootstrap credential for a shared deployment. 
V4 creates the poll, option, and vote tables and seeds one demo poll on the first live program. V5 seeds votes.
Do not edit migrations already applied to a database; use a new versioned
migration for later changes.

## Authentication

Register with `POST /api/auth/register`:

```json
{
  "username": "demo_user",
  "email": "demo@example.com",
  "password": "LocalDemo123!"
}
```

New accounts receive the `USER` role. Registration and login return `200 OK`
with an `accessToken` and `user` object. Log in with `POST /api/auth/login`:

```json
{
  "email": "demo@example.com",
  "password": "LocalDemo123!"
}
```

Send the returned token on protected routes:

```http
Authorization: Bearer <accessToken>
```

To make a local moderator, register an account, then update its role in the
local database:

```bash
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

```sql
UPDATE app_user SET role = 'MODERATOR' WHERE email = 'demo@example.com';
```

Log in again after changing a role so the new token contains the updated role.
The admin API can also promote a user to moderator. Admins do not automatically
get moderator access to program endpoints.

## API routes


| Method   | Path                                             | Access                      | Current result                                     |
|----------|--------------------------------------------------|-----------------------------|----------------------------------------------------|
| `POST`   | `/api/auth/register`                             | Public                      | `200`, token and user                              |
| `POST`   | `/api/auth/login`                                | Public                      | `200`, token and user                              |
| `GET`    | `/api/users/me`                                  | Authenticated               | `200`, current user                                |
| `GET`    | `/api/admin/users`                               | ADMIN                       | `200`, paged user DTOs                             |
| `PUT`    | `/api/admin/users/{id}/moderator`                | ADMIN                       | `200`, promoted user DTO                           |
| `GET`    | `/api/programs`                                  | Public                      | `200`, paged programs; optional status             |
| `GET`    | `/api/programs/{id}`                             | Public                      | `200`, program                                     |
| `POST`   | `/api/programs`                                  | MODERATOR                   | `201`, created program                             |
| `PUT`    | `/api/programs/{id}`                             | Owning MODERATOR            | `200`, updated program                             |
| `DELETE` | `/api/programs/{id}`                             | Owning MODERATOR            | `204`                                              |
| `POST`   | `/api/programs/{programId}/comments`             | Authenticated; program LIVE | `201`, created comment                             |
| `GET`    | `/api/programs/{programId}/comments`             | Public                      | `200`, paged comments                              |
| `DELETE` | `/api/programs/{programId}/comments/{commentId}` | Author or owning MODERATOR  | `204`                                              |
| `POST`   | `/api/comments/{commentId}/likes`                | Authenticated               | `201`, comment response for both toggle directions |
| `POST`   | `/api/programs/{programId}/polls`                | Owning MODERATOR            | `201`, created poll                                |
| `GET`    | `/api/programs/{programId}/polls`                | Public                      | `200`, all polls                                   |
| `POST`   | `/api/polls/{pollId}/vote`                       | Authenticated               | `201`, updated poll                                |
| `PATCH`  | `/api/polls/{pollId}/close`                      | Owning MODERATOR            | `201`, updated poll                                |

Note: The role ADMIN has full access, so even on MODERATOR / Owning MODERATOR / Author.

```http
GET /api/programs?status=LIVE&page=0&size=20&sort=startTime,asc
```

Page numbering starts at 0. The default page size is 20 and the maximum is 100.
Program listing defaults to sorting by `startTime` and `id`. Comment listing
does not currently set a default sort; request one explicitly when needed:

```http
GET /api/programs/10/comments?page=0&size=20&sort=createdAt,desc
```

### Admin user management

Use an ADMIN token to list users:

```http
GET /api/admin/users?page=0&size=20
```

The paged response includes id, username, email, and role, with no password
fields. Promote a user with `PUT /api/admin/users/{id}/moderator` and no request
body. Repeating the request for an existing moderator leaves the role unchanged.
An ADMIN target cannot be changed through this endpoint; a missing user returns
404. After promotion, the user needs to log in again for moderator permissions
to appear in their token.

### Like and unlike

`POST /api/comments/{commentId}/likes` toggles the current user's like and
requires no body. The user ID comes from the token. A like adds the row; calling
the endpoint again removes it. The current controller returns `201 Created`
with the updated comment response for either action, including the new
`likeCount` and `likedByMe` values. Repeated requests change state each time, so
avoid automatic retries or duplicate submissions. Simultaneous toggles are not
serialized by the application.

### Polls & Votes

Create a poll on a live program with `POST /api/programs/{programId}/polls`
(owning MODERATOR).
Options must be between 2 and 4; fewer or more returns `400`. A program that is not
live returns `409`. Options are stored in the order sent.

`GET /api/programs/{programId}/polls` returns all polls of a program, oldest
first. Each option has `voteCount`, `percentage`, and `votedByMe`. Percentages add up to 100 when there is at least one vote.

`PUT /api/polls/{pollId}/close` closes a poll manually. Polls with `closesAt` in the past are closed automatically by a
scheduled job that runs every 30 seconds.

`POST /api/polls/{pollId}/vote` allows authenticated users to vote on a live poll, only once.


## Real-time updates (WebSocket)

The backend uses WebSocket with STOMP to deliver real-time comment updates to subscribed clients. Clients connect to the WebSocket endpoint and subscribe to the comment topic for a specific program.

### WebSocket destination

```text
/topic/programs/{programId}/comments
/topic/programs/{programId}/polls
```

### Supported events

The backend currently publishes the following event types:

| Event type        | Description                                                    |
|-------------------|----------------------------------------------------------------|
| `COMMENT_CREATED` | A new comment has been created.                                |
| `COMMENT_DELETED` | A comment has been deleted.                                    |
| `LIKE_CHANGED`    | A comment's like count has changed.                            |
| `POLL_CREATED`    | A poll was created. Topic: `/polls`.                           |
| `POLL_CLOSED`     | A poll was closed, manually or automatically. Topic: `/polls`. |
| `POLL_VOTED`      | A new vote was added on a poll. Topic: `/polls`.               |


### Event structure

All WebSocket notifications use a common event structure:

```json
{
  "type": "COMMENT_CREATED",
  "programId": 5,
  "payload": {},
  "sentAt": "2026-12-11T09:30:00Z"
}
```

The payload depends on the event type:

- COMMENT_CREATED: contains the created comment response. 
- COMMENT_DELETED: contains the deleted comment ID. 
- LIKE_CHANGED: contains the comment ID and updated like count.
- POLL_CREATED: contains the created poll response.
- POLL_VOTED: contains the poll with the changed votes.
- POLL_CLOSED: contains the poll id and closedAt.


### Event publishing

Event listeners use `@TransactionalEventListener` with `TransactionPhase.AFTER_COMMIT`.

## Errors

Handled application exceptions and validation failures return a JSON body with
`timestamp`, `status`, `error`, `message`, and `path`. Validation failures also
include `fieldErrors`. Security-filter 401 responses currently have an empty
body, and some malformed or unsupported requests can be returned as 500; see
the known issues in [Handover v2](docs/handover.md).

## Swagger UI

Open `http://localhost:8080/swagger-ui/index.html`; the OpenAPI document is at
`http://localhost:8080/v3/api-docs`.

1. Register or log in to receive a token.
2. Select **Authorize** and paste the token without the `Bearer ` prefix.
3. Expand a route to review its inputs and use **Try it out**.

## Tests

Run the full suite with Java 21 and Docker available:

```bash
./mvnw verify
```

Project contains 2 security error handler tests, 14 controller layer tests, 82 service layer tests and 69 integration tests. The integration tests use an isolated PostgreSQL 16 Testcontainer.
The project does not contain any repository layer tests, and some controllers are not tested yet. This remains an open fragility for future work.
