# Quiz Arena

Backend of a study platform for students: a host opens a room for a subject, uploads
lecture notes and publishes a quiz; the others join and answer it against the clock.

The interesting part is what happens behind the REST API. Every event (a login, a new
room, a finished quiz) is sent to observers over **four technologies at once**: TCP
sockets, Java RMI, gRPC and WebSocket with JSON-RPC.

```mermaid
flowchart LR
    C[Client] -->|REST, JWT| B[Spring Boot backend]
    B --> D[(SQLite)]
    B --> E[EventBroadcaster<br/>one background thread]
    E --> T[TCP<br/>JSON lines]
    E --> R[Java RMI<br/>callbacks]
    E --> G[gRPC<br/>server streaming]
    E --> W[WebSocket<br/>JSON-RPC 2.0]
```

![The same five events as received by the TCP, RMI, gRPC and WebSocket observers](docs/images/observers.webp)

*One login failure, a login, a new room, a new quiz and a finished attempt, as each observer received them. Drawn from the output of the four programs; the students are invented.*

Course project in Distributed Programming at ISEC (Coimbra, 2026/27) by
**Artem Snigur** and **Álvaro González Limón**. The API contract was agreed with two other
student groups: one built the same backend, the other the web client. This repository
contains only our backend.

## What to look at

- **One event, four channels.** Services call `EventBroadcaster` and know nothing about the
  transport. A channel that fails does not stop the others, and a slow observer does not
  delay the HTTP request ([events/](src/main/java/pt/isec/pd/quizarena/events)).
- **Sign-in.** HTTP Basic only for the login, then JWT signed with RS256. Logout revokes the
  token before it expires ([security/](src/main/java/pt/isec/pd/quizarena/security)).
- **Quiz rules on the server.** The correct answer is never sent before the student has
  answered, time limits are checked on the server, and an interrupted attempt continues
  where it stopped.
- **Uploaded PDFs** are turned into text in background threads (Apache PDFBox).

## Run it

Java 17 or newer; Maven is included.

```bash
./mvnw package
java -jar target/quiz-arena-backend-0.0.1-SNAPSHOT.jar
python3 scripts/seed_test_data.py      # optional: rooms, documents, a quiz, five students
```

Or with Docker: `docker compose up -d --build`.

The API is at `http://localhost:8080/api/v1`, with an interactive description at
`http://localhost:8080/swagger-ui.html` (also in [docs/openapi.json](docs/openapi.json)).
The first start creates an administrator, `admin@isec.pt` with the password `Admin123!`.
Set `ADMIN_PASSWORD` to change it before you open the server to anyone else.

## Watch the events

Start the backend, then any of the four observers, each in its own terminal:

```bash
cd tcp && ../mvnw -q compile exec:java
cd rmi && ../mvnw -q compile exec:java
cd grpc && ../mvnw -q compile exec:java
cd websocket-jsonrpc && ../mvnw -q compile exec:java
```

| Technology | Port / URI | Details |
|---|---|---|
| TCP sockets | `9091` | one JSON line per event |
| Java RMI (callback) | registry `1099`, name `QuizArenaEventService` | observers call `registerObserver(callback)` |
| gRPC (server streaming) | `9090` | `rpc SubscribeEvents(SubscribeRequest) returns (stream EventMessage)`, see `grpc/src/main/proto/quiz_arena_events.proto` |
| WebSocket + JSON-RPC 2.0 | `ws://localhost:8080/ws/events` | notification `{"jsonrpc":"2.0","method":"onEvent","params":{...}}`, no token needed |

Each event has `eventType`, `userEmail`, `timestamp` (ISO-8601 UTC), `outcome` (`SUCCESS` / `FAILURE`) and `details`.

| Event | When |
|---|---|
| `AUTH_REGISTER` | every registration attempt (success, invalid fields, domain not allowed, email already used) |
| `AUTH_LOGIN` | every login attempt (success, wrong credentials, blocked user) |
| `ROOM_CREATED` | a host creates a study room |
| `QUIZ_CREATED` | a host publishes a quiz in a room |
| `ATTEMPT_FINISHED` | a student finishes a quiz attempt (with the score) |


The event channels need no sign-in and send user e-mail addresses. That was a
requirement of the course; do not open these ports to the internet.

## State of the API

The contract has 48 endpoints. The 22 mandatory ones and logout work; the rest answer
`501 Not Implemented`.

| Area | Implemented | Returns 501 |
|---|---|---|
| Auth | `POST /auth/register`, `POST /auth/login`, `POST /auth/logout` | — |
| User | `GET /me` | `PUT /me`, `GET /me/stats`, `GET /me/quizzes` |
| Subjects | `GET /subjects`, `GET /me/subjects`, `PUT /me/subjects` | — |
| Rooms | `POST /rooms`, `GET /rooms`, `POST /rooms/join`, `GET /rooms/{roomId}`, `GET /rooms/{roomId}/members` | `GET /me/rooms`, `DELETE /rooms/{roomId}`, `DELETE /rooms/{roomId}/members/me`, `DELETE /rooms/{roomId}/members/{userId}` |
| Documents | `POST /documents`, `GET /documents/{documentId}/text`, `POST /rooms/{roomId}/documents`, `GET /rooms/{roomId}/documents` | `GET /documents`, `GET /documents/{documentId}`, `GET /documents/{documentId}/file`, `POST /rooms/{roomId}/documents/publish` |
| Quizzes | `POST /rooms/{roomId}/quizzes`, `GET /rooms/{roomId}/quizzes`, `GET /rooms/{roomId}/quizzes/{quizId}` | `POST` and `DELETE /rooms/{roomId}/quizzes/generating`, `POST .../{quizId}/close`, `GET .../{quizId}/results`, `POST /questions/{questionId}/error-reports` |
| Attempts | `POST .../attempts/me`, `GET .../attempts/me/next-question`, `POST .../attempts/me/answers`, `GET .../attempts/me` | `GET /me/attempts/{attemptId}` |
| Admin | — | all 8 `/admin/**` endpoints |


## Tests

```bash
./mvnw test
```

They start the server and go through the whole path over HTTP: register, log in, open a
private room, join it with the password, upload notes, publish a quiz and answer it. A TCP
observer listens at the same time and must receive the result. A second test covers
missing, invalid and revoked tokens.

## Licence

MIT, see [LICENSE](LICENSE).
