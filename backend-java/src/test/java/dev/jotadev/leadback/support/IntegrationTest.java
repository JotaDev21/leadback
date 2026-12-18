package dev.jotadev.leadback.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base dos testes de integração: sobe a aplicação inteira numa porta aleatória contra um Postgres real
 * (Testcontainers) e conversa só por HTTP, como o front faria. Cada teste cria a própria empresa,
 * então os testes não dependem uns dos outros nem de ordem.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
@ActiveProfiles("test")
public abstract class IntegrationTest {

    protected static final String PASSWORD = "senhaForte123";

    @Autowired
    protected TestRestTemplate http;

    @Autowired
    protected MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.reset();
    }

    /** Usuário logado: token e ids para montar as chamadas. */
    public record Session(String token, UUID userId, UUID companyId, String email) {
    }

    protected Session register(String companyName) {
        String email = "owner-" + UUID.randomUUID() + "@exemplo.com";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Dona da Empresa");
        body.put("email", email);
        body.put("password", PASSWORD);
        if (companyName != null) {
            body.put("company_name", companyName);
        }
        ResponseEntity<JsonNode> res = call(null, HttpMethod.POST, "/api/auth/register", body);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return session(res.getBody());
    }

    protected Session login(String email, String password) {
        ResponseEntity<JsonNode> res = call(null, HttpMethod.POST, "/api/auth/login",
                Map.of("email", email, "password", password));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        return session(res.getBody());
    }

    protected Session addMember(Session owner) {
        String email = "member-" + UUID.randomUUID() + "@exemplo.com";
        ResponseEntity<JsonNode> res = call(owner, HttpMethod.POST, "/api/users",
                Map.of("name", "Pessoa da Equipe", "email", email, "password", PASSWORD));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return login(email, PASSWORD);
    }

    protected void connectWhatsapp(Session owner, boolean connected) {
        assertThat(call(owner, HttpMethod.PUT, "/api/company/whatsapp", Map.of("connected", connected))
                .getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    protected UUID createContact(Session s, String name) {
        ResponseEntity<JsonNode> res = call(s, HttpMethod.POST, "/api/contacts",
                Map.of("name", name, "phone", randomPhone()));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return UUID.fromString(res.getBody().get("id").asText());
    }

    protected JsonNode inbound(Session s, UUID contactId, String body) {
        ResponseEntity<JsonNode> res = call(s, HttpMethod.POST, "/api/contacts/" + contactId + "/messages/inbound",
                Map.of("body", body));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return res.getBody();
    }

    protected JsonNode send(Session s, UUID contactId, String body) {
        ResponseEntity<JsonNode> res = call(s, HttpMethod.POST, "/api/contacts/" + contactId + "/messages",
                Map.of("body", body));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return res.getBody();
    }

    protected ResponseEntity<JsonNode> call(Session s, HttpMethod method, String path, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (s != null) {
            headers.setBearerAuth(s.token());
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    protected ResponseEntity<JsonNode> get(Session s, String path) {
        return call(s, HttpMethod.GET, path, null);
    }

    /** Chama esperando erro e confere status e code do formato padrão. */
    protected JsonNode expectError(ResponseEntity<JsonNode> res, HttpStatus status, String code) {
        assertThat(res.getStatusCode()).isEqualTo(status);
        assertThat(res.getBody().get("code").asText()).isEqualTo(code);
        assertThat(res.getBody().get("message").asText()).isNotBlank();
        return res.getBody();
    }

    protected static String randomPhone() {
        return "+55 11 9" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
    }

    private static Session session(JsonNode body) {
        JsonNode user = body.get("user");
        return new Session(body.get("access_token").asText(), UUID.fromString(user.get("id").asText()),
                UUID.fromString(user.get("company_id").asText()), user.get("email").asText());
    }
}
