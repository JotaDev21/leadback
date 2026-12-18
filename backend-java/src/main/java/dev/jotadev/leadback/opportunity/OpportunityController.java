package dev.jotadev.leadback.opportunity;

import dev.jotadev.leadback.opportunity.dto.AnalysisResponse;
import dev.jotadev.leadback.opportunity.dto.ChangeOpportunityStatusRequest;
import dev.jotadev.leadback.opportunity.dto.OpportunityResponse;
import dev.jotadev.leadback.opportunity.dto.RecoveredSummaryResponse;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Oportunidades")
public class OpportunityController {

    private final OpportunityService service;

    public OpportunityController(OpportunityService service) {
        this.service = service;
    }

    @PostMapping("/api/contacts/{contactId}/analysis")
    @Operation(summary = "Analisa a conversa e cria/atualiza a oportunidade aberta do contato",
            description = "Devolve categoria, nota, motivo e um texto sugerido para o follow-up.")
    public AnalysisResponse analyze(AuthenticatedUser me, @PathVariable UUID contactId) {
        return service.analyze(me, contactId);
    }

    @GetMapping("/api/opportunities")
    @Operation(summary = "Lista oportunidades por nota (maior primeiro)")
    public PageResponse<OpportunityResponse> list(AuthenticatedUser me,
                                                  @RequestParam(defaultValue = "open") OpportunityStatus status,
                                                  @RequestParam(required = false) OpportunityCategory category,
                                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(me, status, category, page, size);
    }

    @GetMapping("/api/opportunities/{id}")
    @Operation(summary = "Detalhe da oportunidade")
    public OpportunityResponse get(AuthenticatedUser me, @PathVariable UUID id) {
        return service.get(me, id);
    }

    @PatchMapping("/api/opportunities/{id}/status")
    @Operation(summary = "Marca como recuperada, ignorada ou reabre",
            description = "recovered grava recovered_at e é final. ignored pode voltar para open.")
    public OpportunityResponse changeStatus(AuthenticatedUser me, @PathVariable UUID id,
                                            @Valid @RequestBody ChangeOpportunityStatusRequest request) {
        return service.changeStatus(me, id, request.status());
    }

    @GetMapping("/api/opportunities/recovered-summary")
    @Operation(summary = "Quantidade e valor recuperado nos últimos N dias, dia a dia")
    public RecoveredSummaryResponse recoveredSummary(AuthenticatedUser me,
                                                     @RequestParam(defaultValue = "30") @Min(1) @Max(365) int days) {
        return service.recoveredSummary(me, days);
    }
}
