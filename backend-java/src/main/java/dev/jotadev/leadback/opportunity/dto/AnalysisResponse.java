package dev.jotadev.leadback.opportunity.dto;

/** Oportunidade criada ou atualizada pela análise, com o texto sugerido para o follow-up. */
public record AnalysisResponse(OpportunityResponse opportunity, String suggestedFollowup) {
}
