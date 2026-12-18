package dev.jotadev.leadback.outreach;

import dev.jotadev.leadback.messaging.dto.MessageResponse;
import dev.jotadev.leadback.outreach.dto.InboundMessageRequest;
import dev.jotadev.leadback.outreach.dto.InboundResult;
import dev.jotadev.leadback.outreach.dto.SendMessageRequest;
import dev.jotadev.leadback.outreach.dto.SendResult;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contacts/{contactId}/messages")
@Tag(name = "Conversa")
public class OutreachController {

    private final OutreachService service;

    public OutreachController(OutreachService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Mensagens do contato em ordem cronológica")
    public PageResponse<MessageResponse> list(AuthenticatedUser me, @PathVariable UUID contactId,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return service.conversation(me, contactId, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envia mensagem pelo WhatsApp",
            description = "Cancela os follow-ups agendados do contato e agenda os das regras ligadas.")
    public SendResult send(AuthenticatedUser me, @PathVariable UUID contactId,
                           @Valid @RequestBody SendMessageRequest request) {
        return service.send(me, contactId, request);
    }

    @PostMapping("/inbound")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra resposta do cliente",
            description = "Cancela os follow-ups agendados antes da resposta. provider_id repetido é ignorado.")
    public InboundResult receive(AuthenticatedUser me, @PathVariable UUID contactId,
                                 @Valid @RequestBody InboundMessageRequest request) {
        return service.receive(me, contactId, request);
    }
}
