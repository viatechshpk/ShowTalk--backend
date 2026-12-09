# ShowTalk Backend — Handover


## Project summary

ShowTalk is a Java 21 / Spring Boot REST API for discussing scheduled TV
programs. It uses PostgreSQL, Spring Data JPA, Flyway migrations, BCrypt password
hashing, signed JWT access tokens, MapStruct DTO mapping, and Springdoc Swagger
UI. The API and database schema are organized by technical layer. There is no
poll, chat, Kafka, or WebSocket feature implemented in the source currently in
this checkout; those dependencies are present but the features are future work.

The project currently includes:

- Registration and login. New accounts are assigned `USER`; credentials are
  checked with BCrypt and successful responses include a signed access token.
- Current-user profile at `GET /api/users/me`.
- Public program listing, status filtering, and program detail. Moderators can
  create, update, and delete programs; update/delete are limited to the program's
  assigned moderator.
- Comments on live programs, paged comment listing with author and like details,
  and comment deletion by its author or the program's moderator.
- Like/unlike toggle through `POST /api/comments/{commentId}/likes`.
- Admin-only paged user listing and promotion of a user to moderator.
- Application exception JSON responses, validation, OpenAPI docs, CORS, and
  three Flyway migrations for schema, demo data, and an admin account.

| ID | Requirement | Status  |
|---|---|---------|
| FR-1 | Setup | Done    |
| FR-2 | Register and login | Done    |
| FR-3 | Roles and security | Done    |
| FR-4 | Programs CRUD | Done    |
| FR-5 | Post and list comments | Done |
| FR-6 | Bad-word validation | Done |
| FR-7 | Delete comments and like | Done |
| FR-8 | Error handling | Done |



**Packages**
- com.viatech.showTalk.controller — API endpoints.
- com.viatech.showTalk.service — application logic.
- com.viatech.showTalk.repositories — database access.
- com.viatech.showTalk.entites — database entity classes.
- com.viatech.showTalk.DTO — request and response data objects.
- com.viatech.showTalk.config — application and security configuration.
- com.viatech.showTalk.exceptions — error types and error handling.
- com.viatech.showTalk.utils — helper code, including JWT utilities.
- com.viatech.showTalk.utils.mapper — entity-to-DTO mappers.


**Libraries**
- Nimbus JOSE + JWT (com.nimbusds) --> Provides key and JWT-related types used by the security configuration.
- Log4j2 --> Writes application logs.
- Springdoc --> OpenAPI	Provides API documentation and Swagger UI.
- Lombok --> Generates common Java code such as constructors, getters, setters, and loggers.
- MapStruct	--> Generates code for mapping between entities and response/request objects.


## Local setup and database

The project uses the Maven wrapper and requires Java 21. The local database is
PostgreSQL 16 through Docker Compose. The base configuration imports a `.env`
file and requires `POSTGRES_USER` and `POSTGRES_PASSWORD`; the local profile
also imports that file. Generated JWT key files are stored in `.local-keys` for
the local profile. Keep `.env` and private keys out of version control.

The Compose file currently binds database storage to the machine-specific path
`/Users/jori/myVolume/postgres_data`; its declared named volume is not used by
the service. This setup needs adjustment on other machines. The Jenkinsfile
builds with tests skipped and starts the jar in the background without a
readiness check, so a successful pipeline result does not prove that the app
started correctly.

Flyway migrations in the checkout:

1. `V1__init.sql` creates users, programs, comments and likes with constraints.
2. `V2__seed_data.sql` inserts demo accounts, three sample programs, comments
   and likes. Program times are relative to when the migration runs.
3. `V3__create_admin.sql` adds the ADMIN role constraint, program image column,
   unique program-title index and a fixed demo admin credential.

Do not edit a versioned migration already applied to a shared database. Existing
deployment Flyway history was not available for this review, so compatibility
with a particular deployed database has not been confirmed. The admin migration
contains a fixed credential and a comment documenting it; rotate/replace this
bootstrap credential for shared use, and establish which environments have
already applied V3 before changing migration strategy. V3 also handles an
existing email collision only; a preexisting `admin` username with a different
email can still make the migration fail.

Typical local commands from the project root:

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The app listens on port 8080. Swagger UI is at
`http://localhost:8080/swagger-ui/index.html`; the OpenAPI JSON is at
`http://localhost:8080/v3/api-docs`.



## Tests and validation status

The recorded  results :

- 72 non-Docker tests ran: 72 passed  
- 13 admin unit/controller cases passed.
- Four admin database integration tests compiled but were not run because
  Docker was unavailable in that environment.
- The full `./mvnw verify` was still outstanding.

