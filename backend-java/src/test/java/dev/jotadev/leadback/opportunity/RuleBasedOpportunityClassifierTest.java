package dev.jotadev.leadback.opportunity;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jotadev.leadback.messaging.Conversation;
import dev.jotadev.leadback.messaging.Direction;
import dev.jotadev.leadback.messaging.Message;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Casos de tests/domain.test.ts do LeadBack e as demais ramificações do mockIntelligence. */
class RuleBasedOpportunityClassifierTest {

    private static final Instant NOW = Instant.parse("2026-12-18T15:00:00Z");
    private static final UUID COMPANY = UUID.randomUUID();
    private static final Conversation CONVERSATION = new Conversation(COMPANY, UUID.randomUUID(), NOW);
    private static final BigDecimal TICKET = new BigDecimal("1500.00");

    private final RuleBasedOpportunityClassifier classifier = new RuleBasedOpportunityClassifier();
    private final List<Message> messages = new ArrayList<>();

    @Test
    void intencaoDeCompraTemPrioridade() {
        say(Direction.OUTBOUND, "Segue a proposta: R$ 1.500", 30);
        say(Direction.INBOUND, "Gostei. Dá para parcelar?", 29);
        say(Direction.OUTBOUND, "Dá sim, em até 3x.", 28);

        Classification result = classifier.analyze(messages, "Mariana Costa", TICKET, NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.HOT_LEAD);
        assertThat(result.score()).isEqualTo(91);
        assertThat(result.suggestedFollowup()).contains("Mariana").doesNotContain("Costa");
        assertThat(result.estimatedValue()).isEqualByComparingTo(TICKET);
    }

    @Test
    void mensagemDoClienteSemRespostaPedeRetornoDaEmpresa() {
        say(Direction.INBOUND, "Pode me explicar como funciona?", 0);

        Classification result = classifier.analyze(messages, "João", new BigDecimal("500"), NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.AWAITING_REPLY);
        assertThat(result.score()).isEqualTo(85);
        assertThat(result.reason()).contains("ainda não respondeu");
    }

    @Test
    void orcamentoEnviadoSemRetorno() {
        say(Direction.INBOUND, "Quanto fica?", 50);
        say(Direction.OUTBOUND, "Te mandei o orçamento por aqui.", 48);

        Classification result = classifier.analyze(messages, "Ana", TICKET, NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.QUOTE_SENT);
        assertThat(result.score()).isEqualTo(78);
        assertThat(result.suggestedFollowup()).contains("avaliar a proposta");
    }

    @Test
    void conversaParadaHaMaisDeUmaSemanaViraEsquecida() {
        say(Direction.INBOUND, "Oi", 200);
        say(Direction.OUTBOUND, "Oi! Como posso ajudar?", 169);

        Classification result = classifier.analyze(messages, "Bia", TICKET, NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.FORGOTTEN);
        assertThat(result.score()).isEqualTo(45);
    }

    @Test
    void semSinalNenhumFicaComoFollowupPendente() {
        say(Direction.INBOUND, "Oi", 10);
        say(Direction.OUTBOUND, "Oi! Como posso ajudar?", 9);

        Classification result = classifier.analyze(messages, "Leo", TICKET, NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.FOLLOWUP_PENDING);
        assertThat(result.score()).isEqualTo(60);
        assertThat(result.suggestedFollowup()).contains("retomar nossa conversa");
    }

    @Test
    void palavraDeCompraDitaPelaEmpresaNaoConta() {
        say(Direction.OUTBOUND, "Quando quiser fechar, me avisa.", 5);

        Classification result = classifier.analyze(messages, "Leo", TICKET, NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.FOLLOWUP_PENDING);
    }

    @Test
    void ordemDeChegadaNaoImportaUsaOrdemCronologica() {
        say(Direction.INBOUND, "Pode me explicar?", 1);
        say(Direction.OUTBOUND, "Claro! Funciona assim...", 2);

        Classification result = classifier.analyze(messages, "Leo", TICKET, NOW);

        assertThat(result.category()).isEqualTo(OpportunityCategory.AWAITING_REPLY);
    }

    private void say(Direction direction, String body, int hoursAgo) {
        messages.add(new Message(CONVERSATION, COMPANY, direction, body, null,
                NOW.minus(Duration.ofHours(hoursAgo))));
    }
}
