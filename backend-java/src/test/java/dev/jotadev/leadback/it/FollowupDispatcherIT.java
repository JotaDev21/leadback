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

class FollowupDispatcherIT extends IntegrationTest {

    @Test
    void enviaVencidoERegistraNaConversa() {
        Session owner = register("Estúdio");
        connectWhatsapp(owner, true);
        UUID contact = createContact(owner, "Cliente");
        String id = schedule(owner, contact, "Conseguiu avaliar a proposta?");

        assertThat(dispatch(owner).get("sent").asInt()).isZero();
        clock.advance(Duration.ofHours(2));
        JsonNode report = dispatch(owner);

        assertThat(report.get("sent").asInt()).isEqualTo(1);
        JsonNode followup = get(owner, "/api/followups?contact_id=" + contact).getBody().get("content").get(0);
        assertThat(followup.get("id").asText()).isEqualTo(id);
        assertThat(followup.get("status").asText()).isEqualTo("sent");
        JsonNode messages = get(owner, "/api/contacts/" + contact + "/messages").getBody().get("content");
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).get("direction").asText()).isEqualTo("outbound");
        assertThat(messages.get(0).get("body").asText()).isEqualTo("Conseguiu avaliar a proposta?");

        assertThat(dispatch(owner).get("sent").asInt()).isZero();
    }

    @Test
    void naoEnviaSeOClienteRespondeuDepoisDoAgendamento() {
        Session owner = register("Estúdio");
        connectWhatsapp(owner, true);
        UUID contact = createContact(owner, "Cliente");
        String id = schedule(owner, contact, "Retomando");
        clock.advance(Duration.ofMinutes(30));
        // Resposta gravada com horário anterior ao "agora" mas posterior ao agendamento.
        // O cancelamento imediato já cuida disso; aqui o worker confere de novo antes de enviar.
        call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/messages/inbound", Map.of("body", "Respondi"));

        clock.advance(Duration.ofHours(2));
        dispatch(owner);

        JsonNode followups = get(owner, "/api/followups?contact_id=" + contact).getBody().get("content");
        assertThat(followups.get(0).get("id").asText()).isEqualTo(id);
        assertThat(followups.get(0).get("status").asText()).isEqualTo("cancelled");
        assertThat(get(owner, "/api/contacts/" + contact + "/messages").getBody().get("total_elements").asLong())
                .isEqualTo(1);
    }

    @Test
    void whatsappDesconectadoDeixaAgendadoEApareceComoAtrasado() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");
        schedule(owner, contact, "Retomando");
        clock.advance(Duration.ofHours(2));

        JsonNode report = dispatch(owner);

        assertThat(report.get("sent").asInt()).isZero();
        assertThat(report.get("skipped").asInt()).isEqualTo(1);
        JsonNode overdue = get(owner, "/api/followups/overdue").getBody();
        assertThat(overdue.get("total_elements").asLong()).isEqualTo(1);
        assertThat(overdue.get("content").get(0).get("overdue").asBoolean()).isTrue();

        connectWhatsapp(owner, true);
        assertThat(dispatch(owner).get("sent").asInt()).isEqualTo(1);
    }

    @Test
    void disparoManualSoProcessaAPropriaEmpresa() {
        Session a = register("Empresa A");
        Session b = register("Empresa B");
        connectWhatsapp(a, true);
        connectWhatsapp(b, true);
        schedule(a, createContact(a, "Cliente A"), "Oi A");
        schedule(b, createContact(b, "Cliente B"), "Oi B");
        clock.advance(Duration.ofHours(2));

        assertThat(dispatch(a).get("sent").asInt()).isEqualTo(1);
        assertThat(get(b, "/api/followups?status=scheduled").getBody().get("total_elements").asLong()).isEqualTo(1);

        Session member = addMember(a);
        expectError(call(member, HttpMethod.POST, "/api/followups/dispatch", null), HttpStatus.FORBIDDEN, "FORBIDDEN");
    }

    private String schedule(Session s, UUID contact, String message) {
        return call(s, HttpMethod.POST, "/api/contacts/" + contact + "/followups",
                Map.of("message", message, "scheduled_at", clock.instant().plus(Duration.ofHours(1)).toString()))
                .getBody().get("id").asText();
    }

    private JsonNode dispatch(Session owner) {
        return call(owner, HttpMethod.POST, "/api/followups/dispatch", null).getBody();
    }
}
