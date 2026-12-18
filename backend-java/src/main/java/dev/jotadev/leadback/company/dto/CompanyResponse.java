package dev.jotadev.leadback.company.dto;

import dev.jotadev.leadback.company.Company;
import dev.jotadev.leadback.company.Subscription;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

/** Mesmos campos do tipo {@code Company} do painel, mais fuso e assinatura. */
public record CompanyResponse(UUID id, String name, String segment, LocalTime businessStart, LocalTime businessEnd,
                              String timezone, BigDecimal averageTicket, int agentCount, boolean whatsappConnected,
                              SubscriptionInfo subscription) {

    public record SubscriptionInfo(String plan, String status) {
    }

    public static CompanyResponse from(Company c, Subscription s) {
        return new CompanyResponse(c.getId(), c.getName(), c.getSegment(), c.getBusinessStart(), c.getBusinessEnd(),
                c.getTimezone(), c.getAverageTicket(), c.getAgentCount(), c.isWhatsappConnected(),
                s == null ? null : new SubscriptionInfo(s.getPlan(), s.getStatus()));
    }
}
