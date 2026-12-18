package dev.jotadev.leadback.company;

import dev.jotadev.leadback.company.dto.AutomationRuleResponse;
import dev.jotadev.leadback.company.dto.CompanyResponse;
import dev.jotadev.leadback.company.dto.UpdateAutomationRuleRequest;
import dev.jotadev.leadback.company.dto.UpdateCompanyRequest;
import dev.jotadev.leadback.company.dto.WhatsappConnectionRequest;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Empresa e automação")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping("/api/company")
    @Operation(summary = "Dados da empresa, horário comercial e assinatura")
    public CompanyResponse get(AuthenticatedUser me) {
        return companyService.get(me);
    }

    @PutMapping("/api/company")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Atualiza perfil e horário comercial (owner)")
    public CompanyResponse update(AuthenticatedUser me, @Valid @RequestBody UpdateCompanyRequest request) {
        return companyService.update(me, request);
    }

    @PutMapping("/api/company/whatsapp")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Liga ou desliga a conexão com o WhatsApp (owner)")
    public CompanyResponse whatsapp(AuthenticatedUser me, @Valid @RequestBody WhatsappConnectionRequest request) {
        return companyService.setWhatsappConnected(me, request.connected());
    }

    @GetMapping("/api/automation-rules")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Regras de retorno automático: 24h, 72h e 7 dias (owner)")
    public List<AutomationRuleResponse> rules(AuthenticatedUser me) {
        return companyService.rules(me);
    }

    @PatchMapping("/api/automation-rules/{delayHours}")
    @PreAuthorize("hasRole('OWNER')")
    @Operation(summary = "Liga ou desliga uma regra (owner)")
    public AutomationRuleResponse toggle(AuthenticatedUser me, @PathVariable int delayHours,
                                         @Valid @RequestBody UpdateAutomationRuleRequest request) {
        return companyService.toggleRule(me, delayHours, request.enabled());
    }
}
