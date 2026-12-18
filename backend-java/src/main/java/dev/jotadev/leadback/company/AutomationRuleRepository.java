package dev.jotadev.leadback.company;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutomationRuleRepository extends JpaRepository<AutomationRule, UUID> {

    List<AutomationRule> findByCompanyIdOrderByDelayHoursAsc(UUID companyId);

    List<AutomationRule> findByCompanyIdAndEnabledTrueOrderByDelayHoursAsc(UUID companyId);

    Optional<AutomationRule> findByCompanyIdAndDelayHours(UUID companyId, int delayHours);
}
