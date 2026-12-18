package dev.jotadev.leadback.opportunity;

import dev.jotadev.leadback.messaging.Direction;
import dev.jotadev.leadback.messaging.Message;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Porta fiel do {@code mockIntelligence} (lib/classifier.ts), na mesma ordem de prioridade:
 * intenção de compra → cliente esperando resposta → orçamento enviado → esquecido (> 7 dias) → follow-up.
 */
@Component
public class RuleBasedOpportunityClassifier implements OpportunityClassifier {

    private static final Pattern BUYING = Pattern.compile("quero começar|próximo passo|parcelar|fechar|dentro do que");
    private static final Pattern QUOTE = Pattern.compile("proposta|orçamento|r\\$");
    private static final double FORGOTTEN_AFTER_HOURS = 168;

    @Override
    public Classification analyze(List<Message> messages, String contactName, BigDecimal averageTicket, Instant now) {
        List<Message> sorted = messages.stream().sorted(Comparator.comparing(Message::getCreatedAt)).toList();
        String incoming = sorted.stream()
                .filter(m -> m.getDirection() == Direction.INBOUND)
                .map(m -> m.getBody().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(" "));
        Message last = sorted.isEmpty() ? null : sorted.getLast();
        double ageHours = last == null ? 0 : Duration.between(last.getCreatedAt(), now).toMillis() / 3_600_000.0;

        boolean buying = BUYING.matcher(incoming).find();
        boolean quote = sorted.stream().anyMatch(m -> m.getDirection() == Direction.OUTBOUND
                && QUOTE.matcher(m.getBody().toLowerCase(Locale.ROOT)).find());
        boolean awaitingReply = last != null && last.getDirection() == Direction.INBOUND;

        OpportunityCategory category;
        if (buying) {
            category = OpportunityCategory.HOT_LEAD;
        } else if (awaitingReply) {
            category = OpportunityCategory.AWAITING_REPLY;
        } else if (quote) {
            category = OpportunityCategory.QUOTE_SENT;
        } else if (ageHours > FORGOTTEN_AFTER_HOURS) {
            category = OpportunityCategory.FORGOTTEN;
        } else {
            category = OpportunityCategory.FOLLOWUP_PENDING;
        }

        int score = buying ? 91
                : category == OpportunityCategory.AWAITING_REPLY ? 85
                : quote ? 78
                : ageHours > FORGOTTEN_AFTER_HOURS ? 45
                : 60;

        String reason = buying
                ? "Cliente demonstrou intenção de compra e perguntou sobre contratação."
                : category == OpportunityCategory.AWAITING_REPLY
                ? "A última mensagem é do cliente e a empresa ainda não respondeu."
                : quote
                ? "Uma proposta foi enviada e ainda não recebeu retorno."
                : "A conversa pode ser retomada com uma mensagem de acompanhamento.";

        String firstName = contactName.trim().split(" ")[0];
        String suggestion = "Oi, " + firstName + "! Tudo bem? "
                + (quote ? "Conseguiu avaliar a proposta que te enviei?"
                         : "Vamos retomar nossa conversa sobre o seu projeto?")
                + " Se tiver alguma dúvida, estou por aqui.";

        return new Classification(category, score, averageTicket, reason, suggestion);
    }
}
