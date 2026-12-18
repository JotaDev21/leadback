package dev.jotadev.leadback.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jotadev.leadback.support.IntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

class OpportunityIT extends IntegrationTest {

    @Test
    void semMensagemNaoHaOQueAnalisar() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");

        expectError(call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null),
                HttpStatus.UNPROCESSABLE_ENTITY, "NOTHING_TO_ANALYZE");
    }

    @Test
    void analiseCriaUmaOportunidadeAbertaPorContatoComTicketDaEmpresa() {
        Session owner = register("Estúdio");
        call(owner, HttpMethod.PUT, "/api/company", Map.of("name", "Estúdio", "business_start", "09:00",
                "business_end", "18:00", "average_ticket", 1800, "agent_count", 1));
        UUID contact = createContact(owner, "Mariana Costa");
        inbound(owner, contact, "Pode me explicar como funciona?");

        JsonNode first = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null).getBody();
        assertThat(first.at("/opportunity/category").asText()).isEqualTo("awaiting_reply");
        assertThat(first.at("/opportunity/category_label").asText()).isEqualTo("Aguardando resposta");
        assertThat(first.at("/opportunity/estimated_value").decimalValue()).isEqualByComparingTo("1800");
        assertThat(first.get("suggested_followup").asText()).startsWith("Oi, Mariana!");

        inbound(owner, contact, "Quero começar ainda este mês.");
        JsonNode second = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null).getBody();

        assertThat(second.at("/opportunity/id").asText()).isEqualTo(first.at("/opportunity/id").asText());
        assertThat(second.at("/opportunity/category").asText()).isEqualTo("hot_lead");
        assertThat(second.at("/opportunity/score").asInt()).isEqualTo(91);
        assertThat(get(owner, "/api/opportunities").getBody().get("total_elements").asLong()).isEqualTo(1);
    }

    @Test
    void listaOrdenadaPorNotaComFiltroDeCategoria() {
        Session owner = register("Estúdio");
        UUID quente = createContact(owner, "Quente");
        UUID esperando = createContact(owner, "Esperando");
        inbound(owner, quente, "Dá para parcelar?");
        inbound(owner, esperando, "Oi, tudo bem?");
        call(owner, HttpMethod.POST, "/api/contacts/" + esperando + "/analysis", null);
        call(owner, HttpMethod.POST, "/api/contacts/" + quente + "/analysis", null);

        JsonNode list = get(owner, "/api/opportunities").getBody().get("content");
        assertThat(list).hasSize(2);
        assertThat(list.get(0).get("contact_name").asText()).isEqualTo("Quente");
        assertThat(list.get(1).get("score").asInt()).isEqualTo(85);
        assertThat(get(owner, "/api/opportunities?category=hot_lead").getBody().get("content")).hasSize(1);
        expectError(get(owner, "/api/opportunities?category=morno"), HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST");
    }

    @Test
    void recuperarEntraNoValorRecuperadoEEhFinal() {
        // 900ns: o Postgres arredonda o recovered_at para depois do relógio. Ainda conta no último dia.
        clock.set(Instant.now().truncatedTo(ChronoUnit.SECONDS).plusNanos(900));
        Session owner = register("Estúdio");
        call(owner, HttpMethod.PUT, "/api/company", Map.of("name", "Estúdio", "business_start", "09:00",
                "business_end", "18:00", "average_ticket", 1500, "agent_count", 1));
        UUID contact = createContact(owner, "Cliente");
        inbound(owner, contact, "Quero fechar.");
        String id = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null).getBody()
                .at("/opportunity/id").asText();

        JsonNode recovered = call(owner, HttpMethod.PATCH, "/api/opportunities/" + id + "/status",
                Map.of("status", "recovered")).getBody();
        assertThat(recovered.get("status").asText()).isEqualTo("recovered");
        assertThat(recovered.get("recovered_at").asText()).isNotBlank();

        expectError(call(owner, HttpMethod.PATCH, "/api/opportunities/" + id + "/status", Map.of("status", "open")),
                HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_STATUS_TRANSITION");

        JsonNode summary = get(owner, "/api/opportunities/recovered-summary?days=7").getBody();
        assertThat(summary.get("recovered_count").asInt()).isEqualTo(1);
        assertThat(summary.get("recovered_value").decimalValue()).isEqualByComparingTo("1500");
        assertThat(summary.get("daily")).hasSize(7);
        assertThat(summary.get("daily").get(6).get("count").asInt()).isEqualTo(1);

        inbound(owner, contact, "Tenho outra dúvida");
        JsonNode reopened = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null).getBody();
        assertThat(reopened.at("/opportunity/id").asText()).isNotEqualTo(id);
    }

    @Test
    void ignoradaPodeReabrirSeNaoHouverOutraAberta() {
        Session owner = register("Estúdio");
        UUID contact = createContact(owner, "Cliente");
        inbound(owner, contact, "Oi");
        String id = call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null).getBody()
                .at("/opportunity/id").asText();

        call(owner, HttpMethod.PATCH, "/api/opportunities/" + id + "/status", Map.of("status", "ignored"));
        assertThat(get(owner, "/api/opportunities?status=ignored").getBody().get("content")).hasSize(1);

        call(owner, HttpMethod.POST, "/api/contacts/" + contact + "/analysis", null);
        expectError(call(owner, HttpMethod.PATCH, "/api/opportunities/" + id + "/status", Map.of("status", "open")),
                HttpStatus.UNPROCESSABLE_ENTITY, "BUSINESS_RULE_VIOLATION");
    }
}
