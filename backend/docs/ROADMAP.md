# 🚀 15-Day Spring Boot Real-Time Chat Backend Roadmap
### *CampCon: College Mini Project with "Learn First, Then Build" Guide*

---

## 📌 The Philosophy: "Understand the Why Before You Type"
Since you are new to WebSockets and STOMP, **never write code you don't understand**. 
Every phase below is broken into two strict halves:
1. 🧠 **Learn First (The Mental Model & Key Concepts):** Read this first. Make sure you can answer the *Self-Check Questions* in your head.
2. 🛠️ **Then Build (The Implementation Tasks):** Open IntelliJ and write the code knowing exactly what each line is doing.

---

## 📚 Primer: The Zero-Knowledge Guide to WebSockets & STOMP

Before looking at the days, read these 3 fundamentals:

### 1. Why HTTP Fails for Chat (and why we need WebSockets)
* **How HTTP Works:** HTTP is a "Request → Response" cycle initiated **only by the client**. The server can never talk to the client on its own.
  * In an HTTP chat, Alice has to ask the server every 2 seconds: *"Do I have new messages? Do I have new messages?"* (This is called **Short Polling**—it wastes server CPU, battery, and bandwidth).
* **How WebSockets Work:**
  * Alice sends an initial HTTP request saying: *"Hey server, let's upgrade our connection to a WebSocket!"* (**The Handshake**).
  * The server agrees. The HTTP connection upgrades to a persistent, bidirectional **TCP pipe**.
  * Now, both Alice and the Server can send messages to each other **at any time without asking first**.

---

### 2. What is STOMP? (The Letter & Envelope Analogy)
* **Raw WebSocket:** Raw WebSocket only provides the open pipe. It has **no rules**. If you send raw text like `"Hello"`, the server has no idea who it's for, whether it's a DM, or what room it belongs to. You would have to manually write a custom JSON parser for every single event.
* **STOMP (Simple Text Oriented Messaging Protocol):** STOMP adds standard "rules" on top of the WebSocket pipe, like putting a letter inside an envelope with an address.
  * **Commands:** `CONNECT`, `SUBSCRIBE`, `SEND`, `MESSAGE`.
  * **Headers:** `destination: /topic/room1`, `content-type: application/json`.
  * **Body:** `{"sender": "Alice", "text": "Hi!"}`.

---

### 3. How Spring's In-Memory Broker Works
Spring Boot has a built-in post office (Message Broker):
* **`/app` Prefix (Client → Server):** When the frontend sends a message to `/app/chat.send`, Spring intercepts it and routes it to your `@MessageMapping` Java method in your controller so you can validate and save it to the database.
* **`/topic` Prefix (Server → Client):** When Spring broadcasts a message to `/topic/room/123`, every client who has run `SUBSCRIBE /topic/room/123` instantly receives a copy.

---

## 📅 The 15-Day Day-by-Day "Learn First, Then Build" Plan

```
Week 1: Fundamentals, WebSockets & Database Architecture
├── Days 1-2:   WebSocket & STOMP Protocol (Echo prototype)
├── Days 3-5:   Database Schema & JPA Entities (The Room Model)
└── Days 6-7:   Real-time Message Pipeline + DB Persistence

Week 2: Security, Group Management & REST APIs
├── Days 8-9:   JWT Auth Revision & REST Security
├── Days 10-11: WebSocket Security (STOMP JWT Interceptor)
└── Days 12-13: Group Chat Operations (Create, Join, Leave, Admin)

Final Stretch: Polish, Integration & Viva Prep
├── Day 14:     Frontend-Backend Integration Testing & CORS
└── Day 15:     Swagger Documentation & Viva/Report Prep
```

---

### 🗓️ Phase 1: WebSocket & STOMP Basics (Days 1–2)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. What is the WebSocket Handshake? (HTTP 101 Switching Protocols).
  2. What is a STOMP Frame? (Command + Headers + Body).
  3. What is `@EnableWebSocketMessageBroker` in Spring?
  4. What is the difference between `registry.setApplicationDestinationPrefixes("/app")` and `registry.enableSimpleBroker("/topic")`?
* **Self-Check Questions:**
  * *Can a server send data through a WebSocket without the client requesting it first?* (Yes, it's full-duplex).
  * *Why do we use `/app` for incoming messages and `/topic` for broadcast messages?* (Because `/app` goes to Java code for processing; `/topic` goes straight to the message broker).

#### 🛠️ 2. Then Build
1. In `backend/pom.xml`, add `spring-boot-starter-websocket` and `spring-boot-starter-web`.
2. Create `config/WebSocketConfig.java`:
   * Implement `WebSocketMessageBrokerConfigurer`.
   * Configure `/ws` endpoint with `.withSockJS()`.
   * Enable `/topic` broker and set `/app` prefix.
3. Create `model/ChatMessage.java` (POJO with `senderId`, `recipientId`, `content`, `timestamp`).
4. Create `controller/ChatController.java` with `@MessageMapping("/send-dm")` using `SimpMessagingTemplate`.
5. Test it using a simple HTML file to see messages moving in real-time.

---

### 🗓️ Phase 2: Database Modeling & The "Room" Model (Days 3–5)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. **The Industry Room Abstraction:** Why a 1-on-1 DM is just a `ChatRoom` with `type = DIRECT` and 2 members, while a Group is `type = GROUP` with N members.
  2. **Compound Database Indexes:** Why searching `(chat_room_id, created_at DESC)` is 100x faster than searching just `chat_room_id`.
  3. **Pagination in Spring Data JPA:** How `Pageable` and `PageRequest.of(page, size)` work under the hood (translates to SQL `LIMIT` and `OFFSET`).
* **Self-Check Questions:**
  * *Why should you never write `messageRepository.findAll()` in a chat app?* (If a group has 50,000 messages, loading all into server RAM will crash the JVM).
  * *How do you know if a room is a DM or a group?* (Check the `type` column).

#### 🛠️ 2. Then Build
1. Setup PostgreSQL or MySQL in `application.yml`.
2. Create JPA Entities:
   * `User`: id, email, passwordHash, displayName.
   * `ChatRoom`: id, name (null for DMs), type (`DIRECT` or `GROUP`), createdAt.
   * `ChatRoomMember`: id, user, chatRoom, role (`ADMIN` or `MEMBER`), joinedAt.
   * `ChatMessage`: id, chatRoom, sender, content, createdAt.
3. Create Repositories with custom JPA query:
   `Page<ChatMessage> findByChatRoomIdOrderByCreatedAtDesc(UUID roomId, Pageable pageable);`
4. Build REST API: `GET /api/rooms/{roomId}/messages?page=0&size=20`.

---

### 🗓️ Phase 3: Real-Time Flow + DB Persistence (Days 6–7)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. **The Life of a Chat Message:**
     ```
     Client sends STOMP frame
       ↳ Spring maps to @MessageMapping
         ↳ ChatService validates sender is a room member
           ↳ ChatMessage saved to SQL Database
             ↳ SimpMessagingTemplate sends to /topic/room/{roomId}
               ↳ All connected clients receive message
     ```
  2. Why database save happens **before** broadcasting (if DB save fails, we must never broadcast a phantom message).
* **Self-Check Questions:**
  * *What happens if Alice is offline when Bob sends a message?* (The message is safely in the SQL database; Alice fetches it via the REST API when she comes back online).

#### 🛠️ 2. Then Build
1. Create `ChatService.java`:
   * Method `saveMessage(UUID roomId, UUID senderId, String content)`.
   * Checks if user belongs to the room.
   * Saves entity to `ChatMessageRepository`.
2. Update `ChatController.java`:
   * Instead of in-memory, inject `ChatService`.
   * Broadcast saved message to `/topic/room/{roomId}`.

---

### 🗓️ Phase 4: JWT Authentication Revision (Days 8–9)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. What is a JWT? (Header.Payload.Signature).
  2. How password hashing works: Why we NEVER store plain text and how `BCrypt` uses salts.
  3. The Spring Security 6 `SecurityFilterChain` architecture and `OncePerRequestFilter`.
* **Self-Check Questions:**
  * *Can a user tamper with the `userId` inside a JWT without the server knowing?* (No, because the HMAC/RSA signature will become invalid).

#### 🛠️ 2. Then Build
1. Add `spring-boot-starter-security` and `jjwt-api`.
2. Build `POST /api/auth/register` (hash password with `BCryptPasswordEncoder`).
3. Build `POST /api/auth/login` (verify password, return JWT token).
4. Implement `JwtAuthenticationFilter` to validate Bearer tokens for standard REST routes.

---

### 🗓️ Phase 5: Securing WebSockets with STOMP JWT (Days 10–11)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. **The Browser WebSocket Limitation:** When a browser opens a WebSocket (`new WebSocket(...)`), the browser API does NOT allow you to set custom HTTP headers (like `Authorization: Bearer ...`).
  2. **The Industry Solution:** STOMP allows custom headers in the `CONNECT` frame!
     ```
     CONNECT
     Authorization: Bearer eyJhbGciOi...
     ```
  3. What is a Spring `ChannelInterceptor`? (It intercepts messages passing through the inbound WebSocket channel before they hit controllers).
* **Self-Check Questions:**
  * *How does Spring know who is sending a WebSocket message?* (The interceptor validates the token on `CONNECT` and calls `accessor.setUser(authentication)`, attaching the user's `Principal`).

#### 🛠️ 2. Then Build
1. In `WebSocketConfig.java`, implement `configureClientInboundChannel(ChannelRegistration registration)`.
2. Add a `ChannelInterceptor`:
   * Intercept `StompCommand.CONNECT`.
   * Extract `Authorization` header.
   * Verify JWT using your `JwtService`.
   * Set `accessor.setUser(new UsernamePasswordAuthenticationToken(...))`.
3. In `ChatController`, inject `Principal principal` to get the authenticated user ID automatically.

---

### 🗓️ Phase 6: Group Operations & Permissions (Days 12–13)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. Role-Based Access Control (RBAC): Differentiating between `ADMIN` (can add/remove members, rename group) and `MEMBER` (can only chat and leave).
  2. Atomic operations: Creating a group and adding the creator as `ADMIN` in a single `@Transactional` method.
* **Self-Check Questions:**
  * *Can a stranger listen to a private group just by subscribing to `/topic/room/{strangerGroupId}`?* (We prevent this in Spring by checking room membership on subscription!).

#### 🛠️ 2. Then Build
1. `POST /api/rooms/group`: Create a new group room.
2. `POST /api/rooms/{roomId}/members`: Add a student to the group.
3. `DELETE /api/rooms/{roomId}/members/{userId}`: Remove a member (verify caller is `ADMIN`).
4. `DELETE /api/rooms/{roomId}/leave`: Leave group.

---

### 🗓️ Phase 7: Polish, Integration & Viva Prep (Days 14–15)

#### 🧠 1. Learn First
* **Topics to Study:**
  1. What is CORS and why does the browser block requests between port 5173 (frontend) and 8080 (backend)?
  2. What is Swagger/OpenAPI and how does it document REST endpoints automatically?
* **Self-Check Questions:**
  * *Review the 4 Viva questions below and rehearse explaining them in simple English.*

#### 🛠️ 2. Then Build
1. Add `springdoc-openapi-starter-webmvc-ui` for Swagger documentation at `/swagger-ui.html`.
2. Connect your friend's frontend to your backend on local Wi-Fi or localhost.
3. Fix any CORS issues and field naming mismatches.

---

## 🎓 The Mini Project Viva Defense (Top Questions & Answers)

| Examiner Question | What You Say (Simple & Confident) |
| :--- | :--- |
| **Why WebSockets instead of HTTP?** | HTTP is request-driven; the server cannot push messages to a user without the user asking first. WebSockets keep a permanent two-way connection open, allowing instantaneous message delivery with minimal overhead. |
| **What does STOMP do?** | Raw WebSockets only deliver raw text or bytes without any routing rules. STOMP is a messaging protocol running on top of WebSockets that gives us `CONNECT`, `SUBSCRIBE`, and `SEND` commands, routing messages cleanly to specific topics. |
| **How did you secure WebSockets with JWT?** | Browsers cannot send custom headers during the initial WebSocket handshake. We used Spring's `ChannelInterceptor` to read the JWT token inside the STOMP `CONNECT` frame header, validated it, and set the user's `Principal`. |
| **How does your database handle high chat volume?** | We unified DMs and groups under a `ChatRoom` table and indexed `(chat_room_id, created_at DESC)` so that message history queries use index scans instead of slow full-table scans. We also paginate results in chunks of 20. |
| **How would you scale this to 100,000 students across multiple servers?** | Currently, Spring uses an in-memory message broker, which works on a single server. To scale across a cluster of servers, we would plug in **RabbitMQ** or **Redis Pub/Sub** using `enableStompBrokerRelay()`. |
