package dev.jotadev.leadback.company.dto;

import dev.jotadev.leadback.company.AutomationRule;
import java.util.UUID;

public record AutomationRuleResponse(UUID id, int delayHours, boolean enabled) {

    public static AutomationRuleResponse from(AutomationRule r) {
        return new AutomationRuleResponse(r.getId(), r.getDelayHours(), r.isEnabled());
    }
}
