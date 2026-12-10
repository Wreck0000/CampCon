# CampCon — Frontend Integration & API Contract

> **Target Backend:** Spring Boot 4.1.2 (Java 21) + PostgreSQL + WebSocket (STOMP over SockJS)  
> **For:** Frontend Developer  
> **Status:** Complete API Contract (College Dashboard + Announcements + Assignments + News + Discord-style DMs & Groups)

---

## 1. Base URLs & Environment Setup

| Service | Local URL | LAN / Wi-Fi Testing |
| :--- | :--- | :--- |
| **REST API Base** | `http://localhost:8080` | `http://<BACKEND_LOCAL_IP>:8080` |
| **WebSocket (SockJS)** | `http://localhost:8080/ws` | `http://<BACKEND_LOCAL_IP>:8080/ws` |
| **Swagger UI** | `http://localhost:8080/swagger-ui.html` | `http://<BACKEND_LOCAL_IP>:8080/swagger-ui.html` |

### Important Frontend Setup Notes
1. **Authentication Header (REST):** All endpoints except `/api/auth/**` and `/ws/**` require:
   ```http
   Authorization: Bearer <JWT_TOKEN>
   ```
2. **All IDs are `UUID` strings** (e.g., `"550e8400-e29b-41d4-a716-446655440000"`).
3. **All Timestamps are UTC ISO-8601 `Instant` strings** (e.g., `"2026-12-05T02:30:00.123Z"`). Convert to local display time in JS with `new Date(createdAt).toLocaleTimeString()`.
4. **Enums:**
   * `UserRole`: `"STUDENT"` | `"TEACHER"` | `"ADMIN"`
   * `RoomType`: `"DIRECT"` | `"GROUP"`
   * `MemberRole`: `"ADMIN"` | `"MEMBER"`
5. **Vite + `sockjs-client` Gotcha:** If you use React/Vite with `sockjs-client`, add `define: { global: 'window' }` in `vite.config.js` (or SockJS may throw `global is not defined`).

---

## 2. Implementation Status Matrix

| Feature Area | Status |
| :--- | :--- |
| Auth (`register`, `login`, `me`, user search) + Roles (`STUDENT`, `TEACHER`, `ADMIN`) | Live |
| College Dashboard Summary (`GET /api/dashboard`) | Live |
| Announcements (`GET`, `POST`, `DELETE /api/announcements`) + `/topic/announcements` | Live |
| Assignments (`GET`, `POST`, `DELETE /api/assignments`) + `/topic/assignments` | Live |
| Campus News (`GET`, `POST`, `DELETE /api/news`) + `/topic/news` | Live |
| Discord-style DMs & Groups (`lastMessage`, `memberCount`, `discover`, `join`, RBAC) | Live |
| Message History Pagination (`GET /api/rooms/{roomId}/messages`) | Live |
| Real-Time WebSocket (`/app/chat.send` → `/topic/room/{roomId}`) + STOMP JWT | Live |
| CORS & Swagger UI (`/swagger-ui.html`) | Live |

---

## 3. REST API Endpoints

### A. Authentication & Users

#### 1. Register Account (Student or Teacher)
* **Endpoint:** `POST /api/auth/register` *(Public)*
* **Request Body:**
  ```json
  {
    "email": "harsh@college.edu",
    "password": "StrongPassword123",
    "displayName": "Harsh",
    "role": "STUDENT",
    "branch": "IS",
    "semester": 5,
    "division": "5B - IS",
    "rollNo": "44"
  }
  ```
  *(Note: `role`, `branch`, `semester`, `division`, `rollNo` are optional; `role` defaults to `"STUDENT"`. Pass `"TEACHER"` for faculty accounts.)*
* **Response (`201 Created`):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": "11111111-1111-1111-1111-111111111111",
      "email": "harsh@college.edu",
      "displayName": "Harsh",
      "role": "STUDENT",
      "branch": "IS",
      "semester": 5,
      "division": "5B - IS",
      "rollNo": "44",
      "createdAt": "2026-12-05T02:30:00Z"
    }
  }
  ```
* **Errors:** `409 Conflict` if email already exists; `400 Bad Request` on invalid input.

#### 2. Login
* **Endpoint:** `POST /api/auth/login` *(Public)*
* **Request Body:** `{ "email": "harsh@college.edu", "password": "StrongPassword123" }`
* **Response (`200 OK`):** Same shape as `/register` (`{ token, user }`).
* **Errors:** `401 Unauthorized` on wrong email/password.

#### 3. Get Current Logged-in Profile
* **Endpoint:** `GET /api/users/me` *(Auth Required)*
* **Response (`200 OK`):** `UserResponse` object (same shape as `user` above).

#### 4. Search Users (for starting DMs or adding to Groups)
* **Endpoint:** `GET /api/users?search=shubham` *(Auth Required)*
* **Response (`200 OK`):**
  ```json
  [
    {
      "id": "22222222-2222-2222-2222-222222222222",
      "email": "shubham@college.edu",
      "displayName": "Shubham",
      "role": "STUDENT",
      "branch": "IS",
      "semester": 5
    }
  ]
  ```

---

### B. College Dashboard & Campus Feed (Announcements, Assignments, News)

> **Role Rules:** Everyone (`STUDENT`, `TEACHER`, `ADMIN`) can view the dashboard, announcements, assignments, and news. Only `TEACHER` or `ADMIN` can post (`POST`) or delete (`DELETE`) them (`403 Forbidden` for `STUDENT`).

#### 5. College Dashboard Summary (For Home Tiles/Boxes)
* **Endpoint:** `GET /api/dashboard` *(Auth Required)*
* **Response (`200 OK`):**
  ```json
  {
    "user": { "id": "...", "displayName": "Harsh", "role": "STUDENT", "branch": "IS", "semester": 5, "division": "5B - IS", "rollNo": "44" },
    "announcementCount": 4,
    "assignmentCount": 3,
    "newsCount": 5,
    "directRoomCount": 2,
    "groupRoomCount": 3,
    "recentAnnouncements": [ /* top 3 AnnouncementResponse */ ],
    "upcomingAssignments": [ /* top 3 AssignmentResponse */ ],
    "latestNews": [ /* top 3 NewsResponse */ ]
  }
  ```

#### 6. Announcements
* **List (`GET /api/announcements?category=EXAM&page=0&size=20`):** *(All authenticated users)* — pinned first, then newest first.
* **Post (`POST /api/announcements`):** *(`TEACHER` / `ADMIN` only)*
  ```json
  {
    "title": "Internal Assessment 2 Schedule",
    "content": "IA-2 starts from Dec 18. Hall tickets available in admin block.",
    "category": "EXAM",
    "pinned": true
  }
  ```
* **Delete (`DELETE /api/announcements/{id}`):** *(Author or `ADMIN` only)* → `204 No Content`

#### 7. Assignments
* **List (`GET /api/assignments?subject=DBMS&page=0&size=20`):** *(All authenticated users)* — ordered by `dueDate ASC`.
* **Post (`POST /api/assignments`):** *(`TEACHER` / `ADMIN` only)*
  ```json
  {
    "title": "ER Diagram & Normalization Lab",
    "description": "Submit PDF report covering 1NF through BCNF for your mini project schema.",
    "subject": "DBMS",
    "dueDate": "2026-12-20T18:30:00Z",
    "maxMarks": 25,
    "attachmentUrl": "https://college.edu/files/dbms-lab.pdf"
  }
  ```
* **Delete (`DELETE /api/assignments/{id}`):** *(Creator or `ADMIN` only)* → `204 No Content`

#### 8. Campus News
* **List (`GET /api/news?tag=PLACEMENT&page=0&size=20`):** *(All authenticated users)* — newest first.
* **Post (`POST /api/news`):** *(`TEACHER` / `ADMIN` only)*
  ```json
  {
    "title": "Annual Hackathon Registrations Open",
    "summary": "24-hour campus hackathon on Jan 10 with prizes worth 50k.",
    "content": "Form teams of 2-4 students and register at the CS department desk...",
    "tag": "TECH"
  }
  ```
* **Delete (`DELETE /api/news/{id}`):** *(Author or `ADMIN` only)* → `204 No Content`

---

### C. Discord-Style Chat Rooms — DMs & Groups

> **Discord Navigation Tip:** Use `GET /api/rooms` to populate both the **Server/Group Rail** (`type === "GROUP"`) and the **Direct Messages Sidebar** (`type === "DIRECT"`). Each room includes `lastMessage` and `memberCount` and is already sorted by most recent activity!

#### 9. Get My Rooms (Groups & DMs sorted by latest activity)
* **Endpoint:** `GET /api/rooms` *(Auth Required)*
* **Response (`200 OK`):**
  ```json
  [
    {
      "id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
      "name": "CSE Sem 5 Doubts",
      "description": "Ask doubts and share notes",
      "type": "GROUP",
      "isPublic": true,
      "memberCount": 14,
      "lastMessage": {
        "id": "99999999-9999-9999-9999-999999999999",
        "roomId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
        "senderId": "11111111-1111-1111-1111-111111111111",
        "senderName": "Harsh",
        "content": "Anyone solved Q3?",
        "createdAt": "2026-12-05T02:20:00Z"
      },
      "createdAt": "2026-12-05T02:00:00Z"
    },
    {
      "id": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
      "name": null,
      "description": null,
      "type": "DIRECT",
      "isPublic": false,
      "memberCount": 2,
      "lastMessage": null,
      "otherUser": {
        "id": "22222222-2222-2222-2222-222222222222",
        "displayName": "Shubham",
        "email": "shubham@college.edu",
        "role": "STUDENT",
        "branch": "IS",
        "semester": 5
      },
      "createdAt": "2026-12-05T02:05:00Z"
    }
  ]
  ```

#### 10. Discover Public Groups & Join
* **Discover (`GET /api/rooms/discover`):** Lists public `GROUP` rooms the user hasn't joined yet.
* **Join (`POST /api/rooms/{roomId}/join`):** Joins a public group as `MEMBER` (`403` if private, `409` if already joined).

#### 11. Start or Open a 1-on-1 DM (Idempotent)
* **Endpoint:** `POST /api/rooms/direct` *(Auth Required)*
* **Request Body:** `{ "targetUserId": "22222222-2222-2222-2222-222222222222" }`
* **Response (`200 OK` / `201 Created`):** `RoomResponse`

#### 12. Create a Group Room
* **Endpoint:** `POST /api/rooms/group` *(Auth Required)*
* **Request Body:**
  ```json
  {
    "name": "Mini Project Team",
    "description": "Backend + Frontend coordination",
    "isPublic": false,
    "memberIds": ["22222222-2222-2222-2222-222222222222"]
  }
  ```
* **Response (`201 Created`):** `RoomResponse` (creator is `ADMIN`).

#### 13. Get Room Details & Members (Discord Right-Side Member List)
* **Endpoint:** `GET /api/rooms/{roomId}` *(Auth Required — Members Only)*
* **Response (`200 OK`):** Includes `members` with both `userRole` (`STUDENT`/`TEACHER`/`ADMIN`) and room `role` (`ADMIN`/`MEMBER`).

#### 14. Group Member Management
* **Add Member (`POST /api/rooms/{roomId}/members`):** *(`ADMIN` only)* `{ "userId": "..." }` → `201 Created`
* **Remove Member (`DELETE /api/rooms/{roomId}/members/{userId}`):** *(`ADMIN` only)* → `204 No Content`
* **Leave Group (`DELETE /api/rooms/{roomId}/leave`):** → `204 No Content`

---

### D. Message History

#### 15. Fetch Paginated Room Messages
* **Endpoint:** `GET /api/rooms/{roomId}/messages?page=0&size=20` *(Auth Required — Members Only)*
* **CRITICAL UI RULE:** Returned **newest-first (`createdAt DESC`)** — reverse `content` before rendering top-to-bottom.

---

## 4. Real-Time WebSocket & STOMP Protocol

* **Endpoint:** `/ws` (SockJS enabled)
* **Connect Headers:** `{ Authorization: "Bearer <JWT>" }`

| Action | Destination | Notes |
| :--- | :--- | :--- |
| **Subscribe to Room Chat** | `/topic/room/{roomId}` | Receives `MessageResponse` (members only) |
| **Send Room Message** | `/app/chat.send` | `{ "roomId": "<uuid>", "content": "Hello!" }` |
| **Subscribe to Live Announcements** | `/topic/announcements` | Receives `AnnouncementResponse` when a Teacher/Admin posts |
| **Subscribe to Live Assignments** | `/topic/assignments` | Receives `AssignmentResponse` when a Teacher/Admin posts |
| **Subscribe to Live News** | `/topic/news` | Receives `NewsResponse` when a Teacher/Admin posts |

---

## 5. Standard Error Codes & Responses

| Status Code | Meaning |
| :--- | :--- |
| `400 Bad Request` | Validation error / invalid payload |
| `401 Unauthorized` | Missing, invalid, or expired JWT token |
| `403 Forbidden` | Student attempting teacher/admin post, non-member accessing room, or non-`ADMIN` modifying group |
| `404 Not Found` | Resource ID does not exist |
| `409 Conflict` | Email already registered / user already in group |

```json
{
  "timestamp": "2026-12-05T02:25:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Only teachers or admins can publish or delete college feed items"
}
```
