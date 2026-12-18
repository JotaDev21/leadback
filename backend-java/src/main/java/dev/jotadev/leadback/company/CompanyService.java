package dev.jotadev.leadback.company;

import dev.jotadev.leadback.company.dto.AutomationRuleResponse;
import dev.jotadev.leadback.company.dto.CompanyResponse;
import dev.jotadev.leadback.company.dto.UpdateCompanyRequest;
import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.shared.error.NotFoundException;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

    private static final Logger log = LoggerFactory.getLogger(CompanyService.class);

    private final CompanyRepository companies;
    private final SubscriptionRepository subscriptions;
    private final AutomationRuleRepository rules;

    public CompanyService(CompanyRepository companies, SubscriptionRepository subscriptions,
                          AutomationRuleRepository rules) {
        this.companies = companies;
        this.subscriptions = subscriptions;
        this.rules = rules;
    }

    @Transactional(readOnly = true)
    public Company current(AuthenticatedUser me) {
        return companies.findById(me.companyId()).orElseThrow(() -> new NotFoundException("Empresa", me.companyId()));
    }

    @Transactional(readOnly = true)
    public CompanyResponse get(AuthenticatedUser me) {
        return toResponse(current(me));
    }

    @Transactional
    public CompanyResponse update(AuthenticatedUser me, UpdateCompanyRequest r) {
        Company company = current(me);
        String timezone = r.timezone() == null || r.timezone().isBlank() ? company.getTimezone() : r.timezone().trim();
        company.updateProfile(r.name(), r.segment(), r.businessStart(), r.businessEnd(), timezone,
                r.averageTicket(), r.agentCount());
        log.info("Empresa atualizada: companyId={} por userId={}", company.getId(), me.userId());
        return toResponse(company);
    }

    /**
     * Conexão com o WhatsApp. Sem provedor oficial configurado, liga o modo simulado, como a
     * "conexão demonstrativa" do painel.
     */
    @Transactional
    public CompanyResponse setWhatsappConnected(AuthenticatedUser me, boolean connected) {
        Company company = current(me);
        company.setWhatsappConnected(connected);
        log.info("WhatsApp {}: companyId={}", connected ? "conectado" : "desconectado", company.getId());
        return toResponse(company);
    }

    @Transactional(readOnly = true)
    public List<AutomationRuleResponse> rules(AuthenticatedUser me) {
        return rules.findByCompanyIdOrderByDelayHoursAsc(me.companyId()).stream()
                .map(AutomationRuleResponse::from).toList();
    }

    @Transactional
    public AutomationRuleResponse toggleRule(AuthenticatedUser me, int delayHours, boolean enabled) {
        if (!AutomationRule.ALLOWED_DELAYS.contains(delayHours)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Regras existem só para 24, 72 e 168 horas.");
        }
        AutomationRule rule = rules.findByCompanyIdAndDelayHours(me.companyId(), delayHours)
                .orElseGet(() -> rules.save(new AutomationRule(me.companyId(), delayHours, false)));
        rule.setEnabled(enabled);
        return AutomationRuleResponse.from(rule);
    }

    private CompanyResponse toResponse(Company company) {
        return CompanyResponse.from(company, subscriptions.findByCompanyId(company.getId()).orElse(null));
    }
}
