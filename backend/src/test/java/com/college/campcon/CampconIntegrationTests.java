package com.college.campcon;

import com.college.campcon.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Type;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CampconIntegrationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ChatRoomMembersRepository chatRoomMembersRepository;

    @Autowired
    private ChatRoomRepository chatRoomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private NewsPostRepository newsPostRepository;

    private MockMvc mockMvc;
    private final List<UUID> createdUserIds = new ArrayList<>();
    private final List<UUID> createdRoomIds = new ArrayList<>();
    private final List<UUID> createdAnnouncementIds = new ArrayList<>();
    private final List<UUID> createdAssignmentIds = new ArrayList<>();
    private final List<UUID> createdNewsIds = new ArrayList<>();

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @AfterEach
    void cleanup() {
        for (UUID id : createdAnnouncementIds) {
            announcementRepository.findById(id).ifPresent(announcementRepository::delete);
        }
        for (UUID id : createdAssignmentIds) {
            assignmentRepository.findById(id).ifPresent(assignmentRepository::delete);
        }
        for (UUID id : createdNewsIds) {
            newsPostRepository.findById(id).ifPresent(newsPostRepository::delete);
        }
        for (UUID userId : createdUserIds) {
            chatRoomMembersRepository.findByUserId(userId).forEach(m -> {
                UUID rId = m.getChatRoom().getId();
                if (!createdRoomIds.contains(rId)) {
                    createdRoomIds.add(rId);
                }
            });
        }
        for (UUID roomId : createdRoomIds) {
            messageRepository.findAll().stream()
                    .filter(m -> m.getChatRoom().getId().equals(roomId))
                    .forEach(messageRepository::delete);
            chatRoomMembersRepository.findByChatRoomIdOrderByJoinedAtAsc(roomId)
                    .forEach(chatRoomMembersRepository::delete);
            chatRoomRepository.findById(roomId).ifPresent(chatRoomRepository::delete);
        }
        for (UUID userId : createdUserIds) {
            userRepository.findById(userId).ifPresent(userRepository::delete);
        }
        createdAnnouncementIds.clear();
        createdAssignmentIds.clear();
        createdNewsIds.clear();
        createdRoomIds.clear();
        createdUserIds.clear();
    }

    private record TestUserSession(UUID id, String email, String displayName, String role, String token) {
    }

    private TestUserSession registerUser(String prefix, String displayName) throws Exception {
        return registerUser(prefix, displayName, "STUDENT");
    }

    private TestUserSession registerUser(String prefix, String displayName, String role) throws Exception {
        String email = prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@college.edu";
        String body = objectMapper.writeValueAsString(Map.of(
                "email", email,
                "password", "StrongPass123",
                "displayName", displayName,
                "role", role,
                "branch", "IS",
                "semester", 5,
                "division", "5B - IS",
                "rollNo", "44"
        ));

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value(role))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        UUID userId = UUID.fromString(json.get("user").get("id").asText());
        createdUserIds.add(userId);
        return new TestUserSession(userId, email, displayName, role, json.get("token").asText());
    }

    @Test
    void authAndUserEndpointsWorkEndToEnd() throws Exception {
        TestUserSession harsh = registerUser("harsh", "Harsh");
        TestUserSession shubham = registerUser("shubham", "Shubham");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", harsh.email(),
                                "password", "StrongPass123",
                                "displayName", "Harsh Duplicate"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", harsh.email(),
                                "password", "StrongPass123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", harsh.email(),
                                "password", "WrongPassword"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + harsh.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(harsh.id().toString()))
                .andExpect(jsonPath("$.displayName").value("Harsh"))
                .andExpect(jsonPath("$.branch").value("IS"))
                .andExpect(jsonPath("$.semester").value(5));

        mockMvc.perform(get("/api/users?search=" + shubham.email())
                        .header("Authorization", "Bearer " + harsh.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(shubham.id().toString()))
                .andExpect(jsonPath("$[0].displayName").value("Shubham"));
    }

    @Test
    void collegeFeedTeacherRbacAndDashboardWorkEndToEnd() throws Exception {
        TestUserSession teacher = registerUser("prof", "Prof. Sharma", "TEACHER");
        TestUserSession student = registerUser("stud", "Shubham", "STUDENT");

        mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + student.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Student Fake Notice",
                                "content", "Should fail"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/assignments")
                        .header("Authorization", "Bearer " + student.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Student Fake Assignment",
                                "description", "Should fail",
                                "subject", "DBMS",
                                "dueDate", Instant.now().plus(3, ChronoUnit.DAYS).toString()
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/news")
                        .header("Authorization", "Bearer " + student.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Student Fake News",
                                "content", "Should fail"
                        ))))
                .andExpect(status().isForbidden());

        MvcResult annRes = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + teacher.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "IA-2 Schedule",
                                "content", "Exams start next Monday",
                                "category", "EXAM",
                                "pinned", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorRole").value("TEACHER"))
                .andReturn();
        UUID annId = UUID.fromString(objectMapper.readTree(annRes.getResponse().getContentAsString()).get("id").asText());
        createdAnnouncementIds.add(annId);

        MvcResult asgRes = mockMvc.perform(post("/api/assignments")
                        .header("Authorization", "Bearer " + teacher.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Normalization Lab",
                                "description", "Submit ER diagram PDF",
                                "subject", "DBMS",
                                "dueDate", Instant.now().plus(5, ChronoUnit.DAYS).toString(),
                                "maxMarks", 25
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subject").value("DBMS"))
                .andReturn();
        UUID asgId = UUID.fromString(objectMapper.readTree(asgRes.getResponse().getContentAsString()).get("id").asText());
        createdAssignmentIds.add(asgId);

        MvcResult newsRes = mockMvc.perform(post("/api/news")
                        .header("Authorization", "Bearer " + teacher.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Campus Hackathon 2026",
                                "summary", "Register before Friday",
                                "content", "24h hackathon in Auditorium",
                                "tag", "TECH"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tag").value("TECH"))
                .andReturn();
        UUID newsId = UUID.fromString(objectMapper.readTree(newsRes.getResponse().getContentAsString()).get("id").asText());
        createdNewsIds.add(newsId);

        mockMvc.perform(get("/api/announcements")
                        .header("Authorization", "Bearer " + student.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("IA-2 Schedule"));

        mockMvc.perform(get("/api/assignments?subject=DBMS")
                        .header("Authorization", "Bearer " + student.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Normalization Lab"));

        mockMvc.perform(get("/api/news")
                        .header("Authorization", "Bearer " + student.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Campus Hackathon 2026"));

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + student.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.announcementCount").value(1))
                .andExpect(jsonPath("$.assignmentCount").value(1))
                .andExpect(jsonPath("$.newsCount").value(1));

        mockMvc.perform(delete("/api/announcements/" + annId)
                        .header("Authorization", "Bearer " + student.token()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/announcements/" + annId)
                        .header("Authorization", "Bearer " + teacher.token()))
                .andExpect(status().isNoContent());
        createdAnnouncementIds.remove(annId);
    }

    @Test
    void directRoomsGroupsDiscoveryRbacAndMessageHistoryWorkEndToEnd() throws Exception {
        TestUserSession admin = registerUser("admin", "Harsh");
        TestUserSession member = registerUser("member", "Shubham");
        TestUserSession outsider = registerUser("outsider", "Riya");

        MvcResult dmCreate = mockMvc.perform(post("/api/rooms/direct")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("targetUserId", member.id()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DIRECT"))
                .andExpect(jsonPath("$.otherUser.id").value(member.id().toString()))
                .andReturn();

        UUID dmRoomId = UUID.fromString(objectMapper.readTree(dmCreate.getResponse().getContentAsString()).get("id").asText());
        createdRoomIds.add(dmRoomId);

        mockMvc.perform(post("/api/rooms/direct")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("targetUserId", admin.id()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(dmRoomId.toString()))
                .andExpect(jsonPath("$.otherUser.id").value(admin.id().toString()));

        MvcResult groupCreate = mockMvc.perform(post("/api/rooms/group")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "CSE Sem 4 Doubts",
                                "description", "Public doubt channel",
                                "isPublic", true,
                                "memberIds", List.of(member.id())
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("GROUP"))
                .andExpect(jsonPath("$.name").value("CSE Sem 4 Doubts"))
                .andExpect(jsonPath("$.isPublic").value(true))
                .andReturn();

        UUID groupId = UUID.fromString(objectMapper.readTree(groupCreate.getResponse().getContentAsString()).get("id").asText());
        createdRoomIds.add(groupId);

        mockMvc.perform(get("/api/rooms/discover")
                        .header("Authorization", "Bearer " + outsider.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + groupId + "')]").isNotEmpty());

        mockMvc.perform(get("/api/rooms/" + groupId)
                        .header("Authorization", "Bearer " + outsider.token()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rooms/" + groupId + "/messages")
                        .header("Authorization", "Bearer " + outsider.token()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/rooms/" + groupId + "/members")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("userId", outsider.id()))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/rooms/" + groupId + "/members")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("userId", outsider.id()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("MEMBER"));

        mockMvc.perform(post("/api/rooms/" + groupId + "/members")
                        .header("Authorization", "Bearer " + admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("userId", outsider.id()))))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/rooms/" + groupId + "/members/" + outsider.id())
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/rooms/" + groupId + "/join")
                        .header("Authorization", "Bearer " + outsider.token()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/rooms/" + groupId + "/leave")
                        .header("Authorization", "Bearer " + outsider.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/rooms/" + groupId + "/leave")
                        .header("Authorization", "Bearer " + admin.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/rooms/" + groupId)
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(1))
                .andExpect(jsonPath("$.members[0].userId").value(member.id().toString()))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"));
    }

    @Test
    void webSocketStompRequiresJwtAndPersistsRoomMessages() throws Exception {
        TestUserSession alice = registerUser("alice", "Alice");
        TestUserSession bob = registerUser("bob", "Bob");

        MvcResult groupCreate = mockMvc.perform(post("/api/rooms/group")
                        .header("Authorization", "Bearer " + alice.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "WS Test Room",
                                "memberIds", List.of(bob.id())
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        UUID roomId = UUID.fromString(objectMapper.readTree(groupCreate.getResponse().getContentAsString()).get("id").asText());
        createdRoomIds.add(roomId);

        WebSocketStompClient stompClient = new WebSocketStompClient(
                new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient())))
        );
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());
        String wsUrl = "http://localhost:" + port + "/ws";

        assertThatThrownBy(() -> stompClient.connectAsync(
                wsUrl,
                new WebSocketHttpHeaders(),
                new StompHeaders(),
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS)).isNotNull();

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + alice.token());

        CompletableFuture<JsonNode> receivedPayload = new CompletableFuture<>();
        StompSession session = stompClient.connectAsync(
                wsUrl,
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        session.subscribe("/topic/room/" + roomId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return JsonNode.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                receivedPayload.complete((JsonNode) payload);
            }
        });

        Thread.sleep(200);

        session.send("/app/chat.send", Map.of(
                "roomId", roomId.toString(),
                "content", "Hello STOMP with JWT!"
        ));

        JsonNode node = receivedPayload.get(5, TimeUnit.SECONDS);
        assertThat(node.get("roomId").asText()).isEqualTo(roomId.toString());
        assertThat(node.get("senderId").asText()).isEqualTo(alice.id().toString());
        assertThat(node.get("senderName").asText()).isEqualTo("Alice");
        assertThat(node.get("content").asText()).isEqualTo("Hello STOMP with JWT!");

        session.disconnect();
        stompClient.stop();

        mockMvc.perform(get("/api/rooms/" + roomId + "/messages")
                        .header("Authorization", "Bearer " + bob.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].content").value("Hello STOMP with JWT!"));

        mockMvc.perform(get("/api/rooms")
                        .header("Authorization", "Bearer " + bob.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(roomId.toString()))
                .andExpect(jsonPath("$[0].lastMessage.content").value("Hello STOMP with JWT!"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("CampCon API"));
    }
}
