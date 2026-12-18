package dev.jotadev.leadback.opportunity.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Números do painel inicial: quantas oportunidades voltaram e quanto valem, dia a dia. */
public record RecoveredSummaryResponse(int days, int recoveredCount, BigDecimal recoveredValue, List<Day> daily) {

    public record Day(Instant start, int count, BigDecimal value) {
    }
}
