package dev.jotadev.leadback.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jotadev.leadback.support.IntegrationTest;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class ContactIsolationIT extends IntegrationTest {

    @Test
    void mesmoTelefoneEmOutroFormatoEhDuplicado() {
        Session owner = register("Estúdio");
        ResponseEntity<JsonNode> created = call(owner, HttpMethod.POST, "/api/contacts",
                Map.of("name", "Mariana Costa", "phone", "+55 11 98765-4321"));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().get("phone").asText()).isEqualTo("+5511987654321");

        expectError(call(owner, HttpMethod.POST, "/api/contacts", Map.of("name", "Mari", "phone", "(11) 98765-4321")),
                HttpStatus.CONFLICT, "CONTACT_DUPLICATE_PHONE");

        Session other = register("Outra empresa");
        assertThat(call(other, HttpMethod.POST, "/api/contacts", Map.of("name", "Mariana", "phone", "11987654321"))
                .getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void outraEmpresaNaoVeNemAlteraNada() {
        Session a = register("Empresa A");
        Session b = register("Empresa B");
        UUID contact = createContact(a, "Cliente da A");
        inbound(a, contact, "Oi, quero fechar.");
        UUID opportunity = UUID.fromString(call(a, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null)
                .getBody().at("/opportunity/id").asText());

        expectError(get(b, "/api/contacts/" + contact), HttpStatus.NOT_FOUND, "NOT_FOUND");
        expectError(get(b, "/api/contacts/" + contact + "/messages"), HttpStatus.NOT_FOUND, "NOT_FOUND");
        expectError(call(b, HttpMethod.POST, "/api/contacts/" + contact + "/messages/inbound", Map.of("body", "x")),
                HttpStatus.NOT_FOUND, "NOT_FOUND");
        expectError(call(b, HttpMethod.DELETE, "/api/contacts/" + contact, null), HttpStatus.NOT_FOUND, "NOT_FOUND");
        expectError(get(b, "/api/opportunities/" + opportunity), HttpStatus.NOT_FOUND, "NOT_FOUND");
        expectError(call(b, HttpMethod.PATCH, "/api/opportunities/" + opportunity + "/status",
                Map.of("status", "recovered")), HttpStatus.NOT_FOUND, "NOT_FOUND");

        assertThat(get(b, "/api/contacts").getBody().get("total_elements").asLong()).isZero();
        assertThat(get(b, "/api/opportunities").getBody().get("total_elements").asLong()).isZero();
        assertThat(get(a, "/api/contacts/" + contact).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void mensagensDaEmpresaJuntamOsContatosSemVazarParaOutra() {
        Session a = register("Empresa A");
        Session b = register("Empresa B");
        UUID mariana = createContact(a, "Mariana");
        UUID joao = createContact(a, "João");
        inbound(a, mariana, "Primeira");
        clock.advance(Duration.ofMinutes(1));
        inbound(a, joao, "Segunda");

        JsonNode page = get(a, "/api/messages?size=1&page=1").getBody();
        assertThat(page.get("total_elements").asLong()).isEqualTo(2);
        assertThat(page.at("/content/0/body").asText()).isEqualTo("Segunda");
        assertThat(page.at("/content/0/contact_id").asText()).isEqualTo(joao.toString());
        assertThat(get(b, "/api/messages").getBody().get("total_elements").asLong()).isZero();
        assertThat(get(null, "/api/messages").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void buscaPorNomeOuTelefoneComPaginacao() {
        Session owner = register("Estúdio");
        call(owner, HttpMethod.POST, "/api/contacts", Map.of("name", "Rafael Souza", "phone", "+55 21 99999-1234"));
        createContact(owner, "Ana Lima");
        createContact(owner, "Bruno Alves");

        assertThat(get(owner, "/api/contacts?q=rafa").getBody().get("content")).hasSize(1);
        assertThat(get(owner, "/api/contacts?q=99999").getBody().get("content")).hasSize(1);

        JsonNode page = get(owner, "/api/contacts?size=2&page=0").getBody();
        assertThat(page.get("content")).hasSize(2);
        assertThat(page.get("total_elements").asLong()).isEqualTo(3);
        assertThat(page.get("content").get(0).get("name").asText()).isEqualTo("Ana Lima");
        assertThat(get(owner, "/api/contacts?size=500").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void removerContatoLevaConversaEFollowups() {
        Session owner = register("Estúdio");
        connectWhatsapp(owner, true);
        UUID contact = createContact(owner, "Cliente");
        send(owner, contact, "Oi!");

        assertThat(call(owner, HttpMethod.DELETE, "/api/contacts/" + contact, null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get(owner, "/api/followups").getBody().get("total_elements").asLong()).isZero();
    }
}
