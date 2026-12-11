# CampCon

CampCon is a Spring Boot backend for a college campus dashboard and real-time messaging platform. It combines campus updates (announcements, assignments, and news) with Discord-style direct messages and group chat rooms powered by PostgreSQL, JWT authentication, and STOMP over WebSockets.

## Features

- **Authentication & Role-Based Profiles (`STUDENT`, `TEACHER`, `ADMIN`)**
  - Stateless JWT authentication with BCrypt password hashing.
  - Student/faculty metadata support (`branch`, `semester`, `division`, `rollNo`).
  - User directory search for starting DMs or adding group members.
- **College Home Dashboard (`GET /api/dashboard`)**
  - Single summary payload with counts and latest previews for announcements, assignments, campus news, DMs, and groups.
- **Campus Feed (Announcements, Assignments & News)**
  - Everyone (`STUDENT`, `TEACHER`, `ADMIN`) can view and filter feeds.
  - Only `TEACHER` and `ADMIN` accounts can publish or delete posts (`403 Forbidden` for students).
  - Real-time broadcast topics push new announcements, assignments, and news immediately to connected clients.
- **Discord-Style Chat Rooms (DMs & Groups)**
  - Idempotent 1-on-1 direct message rooms (`DIRECT`) and public/private group rooms (`GROUP`).
  - Room list ordered by latest message activity with `lastMessage`, `memberCount`, and `otherUser` preview for DMs.
  - Public group discovery (`GET /api/rooms/discover`) and self-join (`POST /api/rooms/{roomId}/join`).
  - Room-level RBAC (`ADMIN` / `MEMBER`) for adding/removing members and leaving groups.
  - Paginated message history (`GET /api/rooms/{roomId}/messages`) with `(chat_room_id, created_at DESC)` indexing.
- **Secured Real-Time WebSockets (STOMP + SockJS)**
  - JWT verification on STOMP `CONNECT` frames via `ChannelInterceptor`.
  - Room membership enforcement on `/topic/room/{roomId}` subscriptions and `/app/chat.send` messages.
- **API Documentation & Exception Handling**
  - Standardized JSON error payloads (`ApiError`) across REST endpoints and security filters.
  - Interactive OpenAPI/Swagger UI available at `/swagger-ui.html`.

## Tech Stack

- **Language & Framework:** Java 21, Spring Boot 4.1.2
- **Security:** Spring Security, JJWT (`0.12.6`), BCrypt
- **Database:** PostgreSQL, Spring Data JPA / Hibernate
- **Real-Time Messaging:** Spring WebSocket, STOMP, SockJS
- **API Docs:** `springdoc-openapi-starter-webmvc-ui` (`3.2.0`)
- **Build & Test:** Maven Wrapper (`mvnw`), JUnit 5, Spring Boot Test

## System Architecture

```mermaid
flowchart TB
    Client["Client App & Swagger UI"]

    subgraph Backend["CampCon Spring Boot Backend (Java 21)"]
        Security["Security Layer (JWT Filter & STOMP Auth Interceptor)"]
        API["REST Controllers & STOMP ChatController"]
        Services["Services (Auth, Dashboard, Feed, Rooms, Chat)"]
        Broker["In-Memory STOMP Broker (/topic/*)"]
    end

    DB[("PostgreSQL (campcon)")]

    Client -- "REST + WebSocket (/ws)" --> Security
    Security --> API --> Services
    Services -- "JPA / Hibernate" --> DB
    Services -- "Broadcast" --> Broker
    Broker -- "Live Push" --> Client
```

## Block Diagram

```mermaid
flowchart LR
    Client["Client UI"] --> Auth["1. Auth & Roles (JWT)"]
    Client --> Feed["2. Campus Feed (Announcements, Assignments, News)"]
    Client --> Rooms["3. Discord-Style Rooms (DMs & Groups)"]
    Client <--> WS["4. Real-Time STOMP (/ws)"]

    Auth --> DB[("PostgreSQL")]
    Feed --> DB
    Rooms --> DB
    Feed -. "Live Broadcast" .-> WS
    Rooms -. "Live Chat" .-> WS
```

## Repository Structure

```text
CampCon/
├── README.md
├── backend/
│   ├── docs/
│   │   ├── FRONTEND_API_CONTRACT.md   # REST & WebSocket integration guide for frontend clients
│   │   └── ROADMAP.md                 # Development roadmap & architecture notes
│   ├── src/
│   │   ├── main/java/com/college/campcon/
│   │   │   ├── config/                # WebSocket & OpenAPI configuration
│   │   │   ├── controller/            # REST & STOMP controllers
│   │   │   ├── dto/                   # Request/response records
│   │   │   ├── entity/                # JPA entities & enums
│   │   │   ├── exception/             # Global exception handler & custom exceptions
│   │   │   ├── repository/            # Spring Data JPA repositories
│   │   │   ├── security/              # JWT service, filters & STOMP auth interceptor
│   │   │   └── service/               # Business logic services
│   │   ├── main/resources/
│   │   │   └── application.properties
│   │   └── test/java/com/college/campcon/
│   │       ├── CampconApplicationTests.java
│   │       └── CampconIntegrationTests.java
│   └── pom.xml
└── frontend/                          # Reserved for the frontend client
```

## Getting Started

### Prerequisites

- Java 21
- PostgreSQL running on `localhost:5432` with a database named `campcon`

### Configuration

Default configuration lives in `backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/campcon
spring.datasource.username=postgres
spring.datasource.password=Raj
spring.jpa.hibernate.ddl-auto=update

app.jwt.secret=${JWT_SECRET:campcon-super-secret-jwt-key-change-in-production-at-least-32-bytes-long}
app.jwt.expiration-ms=${JWT_EXPIRATION_MS:86400000}
app.cors.allowed-origin-patterns=${CORS_ALLOWED_ORIGIN_PATTERNS:*}
```

Override sensitive values via environment variables (`JWT_SECRET`, `JWT_EXPIRATION_MS`, `CORS_ALLOWED_ORIGIN_PATTERNS`) in production.

### Run the Backend

```bash
cd backend
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The server starts on `http://localhost:8080` and Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

### Run Tests

```powershell
cd backend
.\mvnw.cmd test
```

## API & WebSocket Overview

Full request/response schemas and integration examples are documented in [backend/docs/FRONTEND_API_CONTRACT.md](backend/docs/FRONTEND_API_CONTRACT.md).

### REST Endpoints

| Group | Method & Path | Access | Description |
| :--- | :--- | :--- | :--- |
| **Auth** | `POST /api/auth/register` | Public | Register a `STUDENT`, `TEACHER`, or `ADMIN` account and receive a JWT |
| **Auth** | `POST /api/auth/login` | Public | Authenticate with email/password and receive a JWT |
| **Users** | `GET /api/users/me` | Authenticated | Fetch current user profile |
| **Users** | `GET /api/users?search=` | Authenticated | Search users by display name or email |
| **Dashboard** | `GET /api/dashboard` | Authenticated | Home summary counts and latest feed previews |
| **Announcements** | `GET /api/announcements` | Authenticated | List announcements (pinned first, newest first) |
| **Announcements** | `POST /api/announcements` | `TEACHER` / `ADMIN` | Create and broadcast an announcement |
| **Announcements** | `DELETE /api/announcements/{id}` | Author / `ADMIN` | Delete an announcement |
| **Assignments** | `GET /api/assignments` | Authenticated | List assignments ordered by due date |
| **Assignments** | `POST /api/assignments` | `TEACHER` / `ADMIN` | Create and broadcast an assignment |
| **Assignments** | `DELETE /api/assignments/{id}` | Creator / `ADMIN` | Delete an assignment |
| **News** | `GET /api/news` | Authenticated | List campus news posts |
| **News** | `POST /api/news` | `TEACHER` / `ADMIN` | Publish and broadcast campus news |
| **News** | `DELETE /api/news/{id}` | Author / `ADMIN` | Delete a news post |
| **Rooms** | `GET /api/rooms` | Authenticated | List user's DMs and groups sorted by recent activity |
| **Rooms** | `GET /api/rooms/discover` | Authenticated | List public groups not yet joined |
| **Rooms** | `POST /api/rooms/direct` | Authenticated | Open or create a 1-on-1 DM room |
| **Rooms** | `POST /api/rooms/group` | Authenticated | Create a group room (creator becomes `ADMIN`) |
| **Rooms** | `POST /api/rooms/{roomId}/join` | Authenticated | Join a public group as `MEMBER` |
| **Rooms** | `GET /api/rooms/{roomId}` | Room Member | Get room details and member list |
| **Rooms** | `POST /api/rooms/{roomId}/members` | Room `ADMIN` | Add a member to a group |
| **Rooms** | `DELETE /api/rooms/{roomId}/members/{userId}` | Room `ADMIN` | Remove a member from a group |
| **Rooms** | `DELETE /api/rooms/{roomId}/leave` | Room Member | Leave a group |
| **Messages** | `GET /api/rooms/{roomId}/messages` | Room Member | Paginated message history (`createdAt DESC`) |

### WebSocket / STOMP

- **SockJS Endpoint:** `/ws`
- **STOMP Connect Header:** `Authorization: Bearer <JWT_TOKEN>`
- **Send Message:** `/app/chat.send` with JSON body `{"roomId": "<uuid>", "content": "..."}`
- **Subscriptions:**
  - `/topic/room/{roomId}` (room members only)
  - `/topic/announcements`
  - `/topic/assignments`
  - `/topic/news`
