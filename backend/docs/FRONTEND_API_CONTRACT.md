# CampCon — Frontend Integration & API Contract

> **Target Backend:** Spring Boot 4.1.2 (Java 21) + PostgreSQL + WebSocket (STOMP over SockJS)  
> **For:** Frontend Developer  
> **Status:** Living contract covering Phases 1–7 (each endpoint is tagged with when it goes live).

---

## 1. Base URLs & Environment Setup

| Service | Local URL | LAN / Wi-Fi Testing |
| :--- | :--- | :--- |
| **REST API Base** | `http://localhost:8080` | `http://<BACKEND_LOCAL_IP>:8080` |
| **WebSocket (SockJS)** | `http://localhost:8080/ws` | `http://<BACKEND_LOCAL_IP>:8080/ws` |
| **Swagger UI** *(Phase 7)* | `http://localhost:8080/swagger-ui.html` | `http://<BACKEND_LOCAL_IP>:8080/swagger-ui.html` |

### Important Frontend Setup Notes
1. **Authentication Header (REST):** All endpoints except `/api/auth/**` and `/ws/**` require:
   ```http
   Authorization: Bearer <JWT_TOKEN>
   ```
2. **All IDs are `UUID` strings** (e.g., `"550e8400-e29b-41d4-a716-446655440000"`).
3. **All Timestamps are UTC ISO-8601 `Instant` strings** (e.g., `"2026-12-05T02:30:00.123Z"`). Convert to local display time in JS with `new Date(createdAt).toLocaleTimeString()`.
4. **Enums:**
   * `RoomType`: `"DIRECT"` | `"GROUP"`
   * `MemberRole`: `"ADMIN"` | `"MEMBER"`
5. **Vite + `sockjs-client` Gotcha:** If you use React/Vite with `sockjs-client`, add `define: { global: 'window' }` in `vite.config.js` (or SockJS may throw `global is not defined`).

---

## 2. Implementation Status Matrix

| Feature Area | Phase | Status |
| :--- | :---: | :--- |
| Phase 1 Public Echo WebSocket (`/topic/public`) | Phase 1 | Live now (temporary prototype) |
| Message History Pagination (`GET /api/rooms/{roomId}/messages`) | Phase 2 | Ready in Phase 2 Step 3 |
| Room Persistent WebSocket (`/app/chat.send` → `/topic/room/{roomId}`) | Phase 3 | Next up |
| Auth (`register`, `login`, `me`, user search) + JWT | Phase 4 | Planned |
| WebSocket STOMP JWT Verification | Phase 5 | Planned |
| DM & Group Management APIs | Phase 6 | Planned |
| CORS Polish & Swagger UI | Phase 7 | Planned |

---

## 3. REST API Endpoints

### A. Authentication & Users *(Phase 4)*

#### 1. Register Student Account
* **Endpoint:** `POST /api/auth/register` *(Public)*
* **Request Body:**
  ```json
  {
    "email": "harsh@college.edu",
    "password": "StrongPassword123",
    "displayName": "Harsh"
  }
  ```
* **Response (`201 Created`):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": "11111111-1111-1111-1111-111111111111",
      "email": "harsh@college.edu",
      "displayName": "Harsh",
      "createdAt": "2026-12-05T02:30:00Z"
    }
  }
  ```
* **Errors:** `409 Conflict` if email already exists; `400 Bad Request` on invalid input.

#### 2. Login
* **Endpoint:** `POST /api/auth/login` *(Public)*
* **Request Body:**
  ```json
  {
    "email": "harsh@college.edu",
    "password": "StrongPassword123"
  }
  ```
* **Response (`200 OK`):** Same shape as `/register` (`{ token, user }`).
* **Errors:** `401 Unauthorized` on wrong email/password.

#### 3. Get Current Logged-in Profile
* **Endpoint:** `GET /api/users/me` *(Auth Required)*
* **Response (`200 OK`):**
  ```json
  {
    "id": "11111111-1111-1111-1111-111111111111",
    "email": "harsh@college.edu",
    "displayName": "Harsh",
    "createdAt": "2026-12-05T02:30:00Z"
  }
  ```

#### 4. Search Users (for starting DMs or adding to Groups)
* **Endpoint:** `GET /api/users?search=shubham` *(Auth Required)*
* **Response (`200 OK`):**
  ```json
  [
    {
      "id": "22222222-2222-2222-2222-222222222222",
      "email": "shubham@college.edu",
      "displayName": "Shubham"
    }
  ]
  ```

---

### B. Chat Rooms — DMs & Groups *(Phase 6; basic create/list in Phase 3)*

> **Design Note:** Both 1-on-1 DMs (`type: "DIRECT"`) and Group Chats (`type: "GROUP"`) are stored as `ChatRoom` objects. For `DIRECT` rooms, `name` is `null` in the database — display the other member's `displayName` on the UI.

#### 5. Get My Rooms (Sidebar List)
* **Endpoint:** `GET /api/rooms` *(Auth Required)*
* **Response (`200 OK`):**
  ```json
  [
    {
      "id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
      "name": "CSE Sem 4 Doubts",
      "type": "GROUP",
      "createdAt": "2026-12-05T02:00:00Z"
    },
    {
      "id": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
      "name": null,
      "type": "DIRECT",
      "otherUser": {
        "id": "22222222-2222-2222-2222-222222222222",
        "displayName": "Shubham",
        "email": "shubham@college.edu"
      },
      "createdAt": "2026-12-05T02:05:00Z"
    }
  ]
  ```

#### 6. Start or Open a 1-on-1 DM (Idempotent)
* **Endpoint:** `POST /api/rooms/direct` *(Auth Required)*
* **Request Body:**
  ```json
  {
    "targetUserId": "22222222-2222-2222-2222-222222222222"
  }
  ```
* **Behavior:** If a `DIRECT` room between you and `targetUserId` already exists, returns the existing room instead of creating a duplicate.
* **Response (`200 OK` / `201 Created`):** Room object (`id`, `name: null`, `type: "DIRECT"`, `createdAt`).

#### 7. Create a Group Room
* **Endpoint:** `POST /api/rooms/group` *(Auth Required)*
* **Request Body:**
  ```json
  {
    "name": "Mini Project Team",
    "memberIds": [
      "22222222-2222-2222-2222-222222222222",
      "33333333-3333-3333-3333-333333333333"
    ]
  }
  ```
* **Behavior:** Automatically adds the creator as `ADMIN` and listed `memberIds` as `MEMBER`.
* **Response (`201 Created`):** Room object (`id`, `name`, `type: "GROUP"`, `createdAt`).

#### 8. Get Room Details & Members
* **Endpoint:** `GET /api/rooms/{roomId}` *(Auth Required — Members Only)*
* **Response (`200 OK`):**
  ```json
  {
    "id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
    "name": "Mini Project Team",
    "type": "GROUP",
    "createdAt": "2026-12-05T02:00:00Z",
    "members": [
      {
        "userId": "11111111-1111-1111-1111-111111111111",
        "displayName": "Harsh",
        "email": "harsh@college.edu",
        "role": "ADMIN",
        "joinedAt": "2026-12-05T02:00:00Z"
      },
      {
        "userId": "22222222-2222-2222-2222-222222222222",
        "displayName": "Shubham",
        "email": "shubham@college.edu",
        "role": "MEMBER",
        "joinedAt": "2026-12-05T02:00:00Z"
      }
    ]
  }
  ```

#### 9. Add Member to Group (`ADMIN` only)
* **Endpoint:** `POST /api/rooms/{roomId}/members` *(Auth Required — `ADMIN` only)*
* **Request Body:**
  ```json
  {
    "userId": "44444444-4444-4444-4444-444444444444"
  }
  ```
* **Response:** `200 OK` / `201 Created`
* **Errors:** `403 Forbidden` if caller is not `ADMIN`; `409 Conflict` if user is already in the room.

#### 10. Remove Member from Group (`ADMIN` only)
* **Endpoint:** `DELETE /api/rooms/{roomId}/members/{userId}` *(Auth Required — `ADMIN` only)*
* **Response:** `204 No Content`

#### 11. Leave a Group
* **Endpoint:** `DELETE /api/rooms/{roomId}/leave` *(Auth Required)*
* **Response:** `204 No Content`

---

### C. Message History *(Phase 2)*

#### 12. Fetch Paginated Room Messages
* **Endpoint:** `GET /api/rooms/{roomId}/messages?page=0&size=20` *(Auth Required in Phase 4+)*
* **Query Params:**
  * `page` (default `0`, zero-indexed)
  * `size` (default `20`, max clamped to `50`)
* **Response (`200 OK` — Spring `Page<MessageResponse>`):**
  ```json
  {
    "content": [
      {
        "id": "99999999-9999-9999-9999-999999999999",
        "roomId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
        "senderId": "11111111-1111-1111-1111-111111111111",
        "senderName": "Harsh",
        "content": "Hey, did you test the login page?",
        "createdAt": "2026-12-05T02:20:00Z"
      }
    ],
    "totalElements": 42,
    "totalPages": 3,
    "number": 0,
    "size": 20,
    "first": true,
    "last": false
  }
  ```
* **CRITICAL UI RULE:** Messages are returned **newest-first (`createdAt DESC`)** so `page=0` gives the latest 20 messages and scrolling up loads `page=1`, `page=2`, etc. Reverse `content` before rendering top-to-bottom (or use `flex-direction: column-reverse`).

---

## 4. Real-Time WebSocket & STOMP Protocol

* **Endpoint:** `/ws` (SockJS enabled, `http://localhost:8080/ws`)
* **Recommended NPM Packages:**
  ```bash
  npm install @stomp/stompjs sockjs-client
  ```

### Target Flow *(Phase 3 + Phase 5)*

| Action | Destination | Headers / Payload |
| :--- | :--- | :--- |
| **Connect** | `http://localhost:8080/ws` | STOMP `connectHeaders`: `{ Authorization: "Bearer <JWT>" }` *(Phase 5+)* |
| **Subscribe to Room** | `/topic/room/{roomId}` | Receives `MessageResponse` JSON whenever anyone in the room sends a message |
| **Send Message** | `/app/chat.send` | `{ "roomId": "<uuid>", "content": "Hello everyone!" }` |

> **Why `senderId` is NOT sent in Phase 5+:** Once JWT security is enabled, the backend extracts the authenticated user from the STOMP `CONNECT` JWT token (`Principal`) so nobody can impersonate another student. *(In Phase 3 before JWT is wired, a temporary `senderId` field may be passed for testing — we'll flag that cleanly when testing Phase 3.)*

### Incoming WebSocket Message Payload (`/topic/room/{roomId}`)
Matches `MessageResponse` identically so your UI uses one unified message component for both REST history and live WebSocket messages:
```json
{
  "id": "99999999-9999-9999-9999-999999999999",
  "roomId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
  "senderId": "11111111-1111-1111-1111-111111111111",
  "senderName": "Harsh",
  "content": "Hello everyone!",
  "createdAt": "2026-12-05T02:20:00Z"
}
```

### Copy-Paste JS Client Snippet (`@stomp/stompjs` + `sockjs-client`)

```javascript
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const token = localStorage.getItem('campcon_token');

const stompClient = new Client({
  webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
  connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
  reconnectDelay: 5000,
  onConnect: () => {
    console.log('Connected to CampCon WS');

    // Subscribe to the currently active room
    stompClient.subscribe(`/topic/room/${activeRoomId}`, (frame) => {
      const incomingMessage = JSON.parse(frame.body);
      // Append incomingMessage to your room message state
    });
  },
  onStompError: (frame) => {
    console.error('STOMP error:', frame.headers['message'], frame.body);
  },
});

stompClient.activate();

// Send a message
function sendMessage(roomId, content) {
  if (!stompClient.connected) return;
  stompClient.publish({
    destination: '/app/chat.send',
    body: JSON.stringify({ roomId, content }),
  });
}
```

---

### Temporary Phase 1 Prototype Endpoints *(Live Right Now Only)*
If testing against the backend *before* Phase 3 is merged:
* **Subscribe:** `/topic/public`
* **Join:** `/app/chat.addUser` with `{ "sender": "Harsh", "type": "JOIN" }`
* **Send:** `/app/chat.sendMessage` with `{ "sender": "Harsh", "content": "Hi!", "type": "CHAT" }`
*(These will be replaced by `/app/chat.send` and `/topic/room/{roomId}` in Phase 3.)*

---

## 5. Standard Error Codes & Responses

| Status Code | Meaning in CampCon | Frontend Action |
| :--- | :--- | :--- |
| `400 Bad Request` | Validation error (blank name/message, invalid UUID) | Show inline validation message |
| `401 Unauthorized` | Missing, invalid, or expired JWT token | Clear token & redirect to `/login` |
| `403 Forbidden` | Non-member accessing a room, or non-`ADMIN` modifying a group | Show "Permission denied" toast |
| `404 Not Found` | Room or User ID does not exist | Show not found state |
| `409 Conflict` | Email already registered / user already in group | Show friendly duplicate warning |

Standard JSON error body:
```json
{
  "timestamp": "2026-12-05T02:25:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Only room admins can add members"
}
```

---

## 6. Recommended Frontend Screens / Components Checklist

1. **Auth Pages (`/login`, `/register`):** Store `token` + `user` in `localStorage` or state; attach `Authorization: Bearer <token>` via an Axios/Fetch interceptor.
2. **Main Chat Layout:**
   * **Left Sidebar:** List of rooms from `GET /api/rooms` (separate or badge `DIRECT` vs `GROUP`), **"New DM"** (user search) & **"New Group"** modal.
   * **Center Chat Panel:**
     * On room select: call `GET /api/rooms/{roomId}/messages?page=0&size=20`, reverse array, and subscribe to `/topic/room/{roomId}` (unsubscribe from previous room when switching!).
     * **"Load Older Messages" / Infinite Scroll Up:** Increment `page` while `!last`.
     * **Message Bubble:** Highlight own messages (`msg.senderId === currentUser.id`) on the right; others on the left with `msg.senderName` and formatted `msg.createdAt`.
   * **Right Drawer (Group Info):** Show members + `ADMIN` badge from `GET /api/rooms/{roomId}`, plus Add/Remove Member controls (only visible if current user's role is `ADMIN`) and Leave Group button.
