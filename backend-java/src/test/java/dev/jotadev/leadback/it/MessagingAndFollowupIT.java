package dev.jotadev.leadback.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jotadev.leadback.support.IntegrationTest;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

class MessagingAndFollowupIT extends IntegrationTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

    @Test
    void semWhatsappConectadoNaoEnvia() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");

        expectError(call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/messages", Map.of("body", "Oi")),
                HttpStatus.UNPROCESSABLE_ENTITY, "WHATSAPP_NOT_CONNECTED");
    }

    @Test
    void envioAgendaRetornoPorRegraNoHorarioComercial() {
        clock.set(Instant.parse("2026-12-18T22:30:00Z")); // 19h30 em SP, depois do expediente
        Session owner = register("Estúdio");
        connectWhatsapp(owner, true);
        call(owner, HttpMethod.PATCH, "/api/automation-rules/72", Map.of("enabled", true));
        UUID contact = createContact(owner, "Mariana Costa");

        JsonNode result = send(owner, contact, "Segue a proposta: R$ 1.500");

        assertThat(result.at("/message/direction").asText()).isEqualTo("outbound");
        assertThat(result.at("/message/provider_id").asText()).startsWith("sim-");
        JsonNode scheduled = result.get("scheduled_followups");
        assertThat(scheduled).hasSize(2);
        for (JsonNode f : scheduled) {
            ZonedDateTime at = Instant.parse(f.get("scheduled_at").asText()).atZone(SP);
            assertThat(at.getHour()).isEqualTo(9);
            assertThat(f.get("status").asText()).isEqualTo("scheduled");
        }
        // 24h depois cai às 19h30 do dia seguinte: vai para as 9h do outro dia.
        assertThat(scheduled.get(0).get("scheduled_at").asText()).isEqualTo("2026-12-20T12:00:00Z");

        JsonNode all = get(owner, "/api/followups?contact_id=" + contact).getBody();
        assertThat(all.get("total_elements").asLong()).isEqualTo(3); // 1 sent + 2 scheduled
    }

    @Test
    void novoEnvioCancelaOsAgendadosAnteriores() {
        Session owner = register("Estúdio");
        connectWhatsapp(owner, true);
        UUID contact = createContact(owner, "Cliente");

        send(owner, contact, "Primeira");
        JsonNode second = send(owner, contact, "Segunda");

        assertThat(second.get("cancelled_followups").asInt()).isEqualTo(1);
        assertThat(get(owner, "/api/followups?status=scheduled&contact_id=" + contact).getBody()
                .get("total_elements").asLong()).isEqualTo(1);
    }

    @Test
    void respostaDoClienteCancelaAgendadosSoDoContato() {
        Session owner = register("Estúdio");
        connectWhatsapp(owner, true);
        UUID mariana = createContact(owner, "Mariana");
        UUID joao = createContact(owner, "João");
        send(owner, mariana, "Oi, Mariana");
        send(owner, joao, "Oi, João");

        clock.advance(java.time.Duration.ofHours(2));
        JsonNode reply = inbound(owner, mariana, "Oi! Vi agora.");

        assertThat(reply.get("cancelled_followups").asInt()).isEqualTo(1);
        assertThat(get(owner, "/api/followups?status=scheduled&contact_id=" + mariana).getBody()
                .get("total_elements").asLong()).isZero();
        assertThat(get(owner, "/api/followups?status=scheduled&contact_id=" + joao).getBody()
                .get("total_elements").asLong()).isEqualTo(1);
        assertThat(get(owner, "/api/followups?status=sent&contact_id=" + mariana).getBody()
                .get("total_elements").asLong()).isEqualTo(1);
    }

    @Test
    void webhookAtrasadoNaoCancelaFollowupCriadoDepoisDaMensagem() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");
        Instant before = clock.instant().minusSeconds(600);
        call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/followups",
                Map.of("message", "Retomando", "delay_hours", 24));

        JsonNode late = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/messages/inbound",
                Map.of("body", "mensagem antiga", "received_at", before.toString())).getBody();

        assertThat(late.get("cancelled_followups").asInt()).isZero();
    }

    @Test
    void mesmoProviderIdNaoGravaDuasVezes() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");
        Map<String, Object> body = Map.of("body", "Oi", "provider_id", "wamid." + UUID.randomUUID());

        JsonNode first = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/messages/inbound", body).getBody();
        JsonNode again = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/messages/inbound", body).getBody();

        assertThat(first.get("duplicate").asBoolean()).isFalse();
        assertThat(again.get("duplicate").asBoolean()).isTrue();
        assertThat(again.at("/message/id").asText()).isEqualTo(first.at("/message/id").asText());
        assertThat(get(owner, "/api/contacts/" + contact + "/messages").getBody().get("total_elements").asLong())
                .isEqualTo(1);
    }

    @Test
    void agendamentoManualPedeHorarioFuturoESoEditaAgendado() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");
        String past = clock.instant().minusSeconds(60).toString();
        String future = clock.instant().plusSeconds(3600).toString();

        JsonNode pastError = expectError(call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/followups",
                Map.of("message", "Oi", "scheduled_at", past)), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(pastError.get("message").asText()).isEqualTo("Escolha um horário no futuro.");
        expectError(call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/followups",
                Map.of("message", "Oi", "scheduled_at", future, "delay_hours", 24)),
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        JsonNode badDelay = expectError(call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/followups",
                Map.of("message", "Oi", "delay_hours", 0)), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(badDelay.get("details").get(0).get("field").asText()).isEqualTo("delay_hours");

        String id = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/followups",
                Map.of("message", "Oi", "scheduled_at", future)).getBody().get("id").asText();
        assertThat(call(owner, HttpMethod.PATCH, "/api/followups/" + id + "/cancel", null).getBody()
                .get("status").asText()).isEqualTo("cancelled");
        expectError(call(owner, HttpMethod.PUT, "/api/followups/" + id, Map.of("message", "x", "scheduled_at", future)),
                HttpStatus.UNPROCESSABLE_ENTITY, "FOLLOWUP_NOT_SCHEDULED");
    }
}
