package dev.jotadev.leadback.followup;

import dev.jotadev.leadback.followup.dto.CreateFollowupRequest;
import dev.jotadev.leadback.followup.dto.DispatchReport;
import dev.jotadev.leadback.followup.dto.FollowupResponse;
import dev.jotadev.leadback.followup.dto.UpdateFollowupRequest;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Follow-ups")
public class FollowupController {

    private final FollowupService service;
    private final FollowupDispatcher dispatcher;
    private final Clock clock;

    public FollowupController(FollowupService service, FollowupDispatcher dispatcher, Clock clock) {
        this.service = service;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @PostMapping("/api/contacts/{contactId}/followups")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agenda um follow-up",
            description = "scheduled_at precisa estar no futuro. Com delay_hours, cai no próximo horário comercial.")
    public FollowupResponse create(AuthenticatedUser me, @PathVariable UUID contactId,
                                   @Valid @RequestBody CreateFollowupRequest request) {
        return service.create(me, contactId, request);
    }

    @GetMapping("/api/followups")
    @Operation(summary = "Lista follow-ups por horário; filtra por status e contato")
    public PageResponse<FollowupResponse> list(AuthenticatedUser me,
                                               @RequestParam(required = false) FollowupStatus status,
                                               @RequestParam(name = "contact_id", required = false) UUID contactId,
                                               @RequestParam(defaultValue = "0") @Min(0) int page,
                                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(me, status, contactId, page, size);
    }

    @GetMapping("/api/followups/overdue")
    @Operation(summary = "Agendados que já passaram do horário e não saíram")
    public PageResponse<FollowupResponse> overdue(AuthenticatedUser me,
                                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.overdue(me, page, size);
    }

    @PutMapping("/api/followups/{id}")
    @Operation(summary = "Edita mensagem e horário (só agendado)")
    public FollowupResponse update(AuthenticatedUser me, @PathVariable UUID id,
                                   @Valid @RequestBody UpdateFollowupRequest request) {
        return service.update(me, id, request);
    }

    @PatchMapping("/api/followups/{id}/cancel")
    @Operation(summary = "Cancela (só agendado)")
    public FollowupResponse cancel(AuthenticatedUser me, @PathVariable UUID id) {
        return service.cancel(me, id);
    }

    @PostMapping("/api/followups/dispatch")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Processa agora os follow-ups vencidos da empresa (owner)",
            description = "O worker já faz isso a cada minuto. Útil para demonstrar o fluxo sem esperar.")
    public DispatchReport dispatchNow(AuthenticatedUser me) {
        return dispatcher.dispatchDue(Instant.now(clock), me.companyId());
    }
}
