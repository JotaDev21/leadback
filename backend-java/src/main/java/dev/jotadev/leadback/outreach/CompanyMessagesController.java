package dev.jotadev.leadback.outreach;

import dev.jotadev.leadback.messaging.dto.MessageResponse;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Conversa")
public class CompanyMessagesController {

    private final OutreachService service;

    public CompanyMessagesController(OutreachService service) {
        this.service = service;
    }

    @GetMapping("/api/messages")
    @Operation(summary = "Mensagens de todos os contatos da empresa em ordem cronológica")
    public PageResponse<MessageResponse> list(AuthenticatedUser me,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return service.companyMessages(me, page, size);
    }
}
