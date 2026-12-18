package dev.jotadev.leadback.opportunity;

import dev.jotadev.leadback.messaging.Message;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Analisa a conversa e diz se há oportunidade, de que tipo e quanto vale tentar (IntelligenceProvider
 * do painel). Hoje é por regras; trocar por um modelo de IA é implementar esta interface.
 */
public interface OpportunityClassifier {

    Classification analyze(List<Message> messages, String contactName, BigDecimal averageTicket, Instant now);
}
