package dev.jotadev.leadback.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import dev.jotadev.leadback.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class AuthAndTeamIT extends IntegrationTest {

    @Test
    void cadastroCriaEmpresaComDefaultsDoLeadBack() {
        Session owner = register(null);

        JsonNode company = get(owner, "/api/company").getBody();
        assertThat(company.get("name").asText()).isEqualTo("Minha empresa");
        assertThat(company.get("business_start").asText()).isEqualTo("09:00:00");
        assertThat(company.get("timezone").asText()).isEqualTo("America/Sao_Paulo");
        assertThat(company.get("whatsapp_connected").asBoolean()).isFalse();
        assertThat(company.at("/subscription/plan").asText()).isEqualTo("demo");
        assertThat(company.at("/subscription/status").asText()).isEqualTo("inactive");

        JsonNode rules = get(owner, "/api/automation-rules").getBody();
        assertThat(rules).hasSize(3);
        assertThat(rules.get(0).get("delay_hours").asInt()).isEqualTo(24);
        assertThat(rules.get(0).get("enabled").asBoolean()).isTrue();
        assertThat(rules.get(2).get("enabled").asBoolean()).isFalse();

        JsonNode me = get(owner, "/api/users/me").getBody();
        assertThat(me.get("role").asText()).isEqualTo("owner");
    }

    @Test
    void emailRepetidoSenhaErradaESemToken() {
        Session owner = register("Estúdio");

        expectError(call(null, HttpMethod.POST, "/api/auth/register",
                Map.of("name", "Outra", "email", owner.email().toUpperCase(), "password", PASSWORD)),
                HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED");
        expectError(call(null, HttpMethod.POST, "/api/auth/login",
                Map.of("email", owner.email(), "password", "errada123")), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        expectError(get(null, "/api/contacts"), HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
    }

    @Test
    void validacaoDevolveCamposEmSnakeCase() {
        JsonNode error = expectError(call(null, HttpMethod.POST, "/api/auth/register",
                        Map.of("name", "", "email", "nao-é-email", "password", "123", "company_name", "x")),
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(error.get("details")).extracting(d -> d.get("field").asText())
                .contains("name", "email", "password");
        assertThat(error.get("request_id").asText()).isNotBlank();
    }

    @Test
    void memberUsaOPainelMasNaoMexeNaEmpresaNemNasRegras() {
        Session owner = register("Estúdio");
        Session member = addMember(owner);

        assertThat(get(member, "/api/company").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get(member, "/api/users").getBody()).hasSize(2);
        createContact(member, "Cliente do Member");

        expectError(call(member, HttpMethod.PUT, "/api/company", Map.of(
                "name", "Tomada", "business_start", "08:00", "business_end", "17:00",
                "average_ticket", 1, "agent_count", 1)), HttpStatus.FORBIDDEN, "FORBIDDEN");
        expectError(get(member, "/api/automation-rules"), HttpStatus.FORBIDDEN, "FORBIDDEN");
        expectError(call(member, HttpMethod.PUT, "/api/company/whatsapp", Map.of("connected", true)),
                HttpStatus.FORBIDDEN, "FORBIDDEN");
        expectError(call(member, HttpMethod.POST, "/api/users",
                Map.of("name", "X", "email", "x@exemplo.com", "password", PASSWORD)), HttpStatus.FORBIDDEN, "FORBIDDEN");
    }

    @Test
    void ownerAtualizaEmpresaComValidacaoDeHorario() {
        Session owner = register("Estúdio");

        expectError(call(owner, HttpMethod.PUT, "/api/company", Map.of(
                "name", "Estúdio", "business_start", "18:00", "business_end", "09:00",
                "average_ticket", 1500, "agent_count", 2)), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");

        ResponseEntity<JsonNode> ok = call(owner, HttpMethod.PUT, "/api/company", Map.of(
                "name", "Estúdio Novo", "segment", "Arquitetura", "business_start", "08:00",
                "business_end", "17:30", "average_ticket", 2500, "agent_count", 2));
        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().get("average_ticket").decimalValue()).isEqualByComparingTo("2500");

        JsonNode rule = call(owner, HttpMethod.PATCH, "/api/automation-rules/72", Map.of("enabled", true)).getBody();
        assertThat(rule.get("enabled").asBoolean()).isTrue();
        expectError(call(owner, HttpMethod.PATCH, "/api/automation-rules/48", Map.of("enabled", true)),
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
    }

    @Test
    void usuarioDesativadoPerdeAcessoNoLogin() {
        Session owner = register("Estúdio");
        Session member = addMember(owner);

        assertThat(call(owner, HttpMethod.PATCH, "/api/users/" + member.userId() + "/deactivate", null)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        expectError(call(null, HttpMethod.POST, "/api/auth/login",
                Map.of("email", member.email(), "password", PASSWORD)), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        expectError(call(owner, HttpMethod.PATCH, "/api/users/" + owner.userId() + "/deactivate", null),
                HttpStatus.UNPROCESSABLE_ENTITY, "BUSINESS_RULE_VIOLATION");
    }
}
