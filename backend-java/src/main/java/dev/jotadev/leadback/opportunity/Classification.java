package dev.jotadev.leadback.opportunity;

import java.math.BigDecimal;

/** Resultado da análise de uma conversa (interface Classification do classifier.ts). */
public record Classification(OpportunityCategory category, int score, BigDecimal estimatedValue, String reason,
                             String suggestedFollowup) {
}
