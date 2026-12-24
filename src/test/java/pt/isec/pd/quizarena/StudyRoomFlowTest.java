package pt.isec.pd.quizarena;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The whole path over real HTTP: register, log in, open a room, join it, publish a quiz and answer it.
// A TCP observer listens at the same time and must receive the event of the finished attempt.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:sqlite:file:flowtest?mode=memory&cache=shared",
        "spring.grpc.server.port=0", "events.tcp.port=19091", "events.rmi.port=11099"})
class StudyRoomFlowTest {

    private static final String PASSWORD = "Passw0rd!";

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = new JsonMapper();

    @Test
    void hostPublishesQuizAndStudentFinishesIt() throws Exception {
        try (Socket observer = new Socket("localhost", 19091)) {
            observer.setSoTimeout(10_000);
            BufferedReader events = new BufferedReader(
                    new InputStreamReader(observer.getInputStream(), StandardCharsets.UTF_8));

            String host = registerAndLogin("host@alunos.isec.pt");
            String student = registerAndLogin("student@alunos.isec.pt");

            String subject = call("GET", "/subjects", host, null, 200).get(0).get("id").asString();
            for (String token : new String[]{host, student}) {
                call("PUT", "/me/subjects", token, "{\"subjectIds\":[\"%s\"]}".formatted(subject), 200);
            }
            JsonNode room = call("POST", "/rooms", host,
                    "{\"name\":\"Exam room\",\"subjectId\":\"%s\",\"visibility\":\"PRIVATE\",\"password\":\"secret1\"}"
                            .formatted(subject), 201);
            String rooms = "/rooms/" + room.get("id").asString();

            // a private room is closed to others until they join with the password
            call("GET", rooms + "/members", student, null, 403);
            String code = room.get("code").asString();
            call("POST", "/rooms/join", student, "{\"code\":\"%s\",\"password\":\"wrong\"}".formatted(code), 403);
            call("POST", "/rooms/join", student, "{\"code\":\"%s\",\"password\":\"secret1\"}".formatted(code), 200);

            String document = uploadText(rooms + "/documents", host, "RS256 signs with a private key.");
            JsonNode quiz = call("POST", rooms + "/quizzes", host, quiz(document), 201);
            String attempt = rooms + "/quizzes/" + quiz.get("id").asString() + "/attempts/me";

            call("POST", attempt, student, null, 201);
            answerNext(attempt, student, 1);
            answerNext(attempt, student, 0);

            JsonNode result = call("GET", attempt, student, null, 200);
            assertEquals(2, result.get("answered").asInt());
            assertEquals(50, result.get("score").asInt()); // percent

            String line;
            do {
                line = events.readLine();
            } while (line != null && !line.contains("ATTEMPT_FINISHED"));
            assertTrue(line != null && line.contains("student@alunos.isec.pt"));
        }
    }

    @Test
    void protectedEndpointsNeedAValidToken() throws Exception {
        call("GET", "/me", null, null, 401);
        call("GET", "/me", "not.a.token", null, 401);

        String token = registerAndLogin("leaver@alunos.isec.pt");
        call("GET", "/me", token, null, 200);
        call("GET", "/admin/users", token, null, 403);
        call("POST", "/auth/logout", token, null, 204);
        call("GET", "/me", token, null, 401);
    }

    // ----- helpers -----

    private String registerAndLogin(String email) throws Exception {
        call("POST", "/auth/register", null,
                "{\"email\":\"%s\",\"name\":\"Test\",\"course\":\"LEI\",\"password\":\"%s\"}".formatted(email, PASSWORD), 201);
        String basic = Base64.getEncoder().encodeToString((email + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/auth/login"))
                .header("Authorization", "Basic " + basic).POST(HttpRequest.BodyPublishers.noBody()).build());
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body()).get("token").asString();
    }

    private void answerNext(String attempt, String token, int option) throws Exception {
        JsonNode question = call("GET", attempt + "/next-question", token, null, 200);
        assertFalse(question.has("correctOption"), "the correct answer must not reach the student early");
        call("POST", attempt + "/answers", token,
                "{\"questionId\":\"%s\",\"chosenOption\":%d}".formatted(question.get("questionId").asString(), option), 200);
    }

    private String uploadText(String path, String token, String text) throws Exception {
        String boundary = "test-boundary";
        String body = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"notes.txt\"\r\n"
                + "Content-Type: text/plain\r\n\r\n" + text + "\r\n--" + boundary + "--\r\n";
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri(path))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build());
        assertEquals(201, response.statusCode(), response.body());
        String id = json.readTree(response.body()).get("id").asString();
        for (int i = 0; i < 50; i++) {  // the text is extracted in a background thread
            for (JsonNode d : call("GET", path, token, null, 200)) {
                if (d.get("id").asString().equals(id) && d.get("textStatus").asString().equals("READY")) return id;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("the document text was never extracted");
    }

    private static String quiz(String document) {
        String question = "{\"text\":\"%s\",\"options\":[\"A\",\"B\",\"C\",\"D\"],\"correctOption\":1,"
                + "\"explanation\":\"Because.\",\"sourceExcerpt\":\"RS256 signs with a private key.\","
                + "\"sourceRef\":\"Page 1\",\"sourceDocumentId\":\"" + document + "\"}";
        return "{\"title\":\"JWT\",\"documentIds\":[\"%s\"],\"difficulty\":\"EASY\",\"devilsAdvocateMode\":false,"
                .formatted(document)
                + "\"secondsPerQuestion\":60,\"expiresAt\":\"" + Instant.now().plus(2, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.SECONDS) + "\",\"questions\":["
                + question.formatted("First?") + "," + question.formatted("Second?") + "]}";
    }

    private JsonNode call(String method, String path, String token, String body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        HttpResponse<String> response = send(request.build());
        assertEquals(expected, response.statusCode(), method + " " + path + " -> " + response.body());
        return response.body().isBlank() ? null : json.readTree(response.body());
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + "/api/v1" + path);
    }
}
