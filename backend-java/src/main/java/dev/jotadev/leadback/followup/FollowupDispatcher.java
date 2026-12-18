package dev.jotadev.leadback.followup;

import dev.jotadev.leadback.company.Company;
import dev.jotadev.leadback.company.CompanyRepository;
import dev.jotadev.leadback.contact.Contact;
import dev.jotadev.leadback.contact.ContactRepository;
import dev.jotadev.leadback.followup.dto.DispatchReport;
import dev.jotadev.leadback.messaging.Direction;
import dev.jotadev.leadback.messaging.MessageLog;
import dev.jotadev.leadback.messaging.MessageRepository;
import dev.jotadev.leadback.messaging.whatsapp.WhatsAppProvider;
import dev.jotadev.leadback.opportunity.OpportunityRepository;
import dev.jotadev.leadback.shared.error.BusinessException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Worker que envia os follow-ups vencidos. No LeadBack em Next.js isso ainda não existe
 * ("o processamento automático de envios permanece pendente"); aqui o FollowupDispatchJob chama a cada minuto.
 * Antes de cada envio reconfere a regra {@link FollowupDispatchPolicy}.
 */
@Component
public class FollowupDispatcher {

    private static final Logger log = LoggerFactory.getLogger(FollowupDispatcher.class);

    private final FollowupRepository followups;
    private final CompanyRepository companies;
    private final ContactRepository contacts;
    private final MessageRepository messages;
    private final MessageLog messageLog;
    private final OpportunityRepository opportunities;
    private final WhatsAppProvider whatsApp;
    private final Clock clock;
    private final int batchSize;

    public FollowupDispatcher(FollowupRepository followups, CompanyRepository companies, ContactRepository contacts,
                              MessageRepository messages, MessageLog messageLog, OpportunityRepository opportunities,
                              WhatsAppProvider whatsApp, Clock clock,
                              @Value("${leadback.followups.dispatcher.batch-size:50}") int batchSize) {
        this.followups = followups;
        this.companies = companies;
        this.contacts = contacts;
        this.messages = messages;
        this.messageLog = messageLog;
        this.opportunities = opportunities;
        this.whatsApp = whatsApp;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    /**
     * Processa um lote numa transação. {@code companyId} nulo = todas as empresas (worker);
     * preenchido = só aquela empresa (botão "processar agora" do owner).
     */
    @Transactional
    public DispatchReport dispatchDue(Instant now, UUID companyId) {
        int sent = 0;
        int cancelled = 0;
        int skipped = 0;
        for (Followup job : followups.claimDue(now, companyId, batchSize)) {
            Instant latestInbound = messages.latestInboundAt(job.getCompanyId(), job.getContactId()).orElse(null);
            if (FollowupDispatchPolicy.customerRepliedSince(job.getCreatedAt(), latestInbound)) {
                job.cancel();
                cancelled++;
                continue;
            }
            if (!FollowupDispatchPolicy.maySend(job.getStatus(), job.getScheduledAt(), job.getCreatedAt(),
                    latestInbound, now)) {
                skipped++;
                continue;
            }
            Company company = companies.findById(job.getCompanyId()).orElseThrow();
            if (!company.isWhatsappConnected()) {
                // Fica agendado e aparece em /api/followups/overdue até a empresa reconectar.
                skipped++;
                continue;
            }
            Contact contact = contacts.findById(job.getContactId()).orElseThrow();
            try {
                WhatsAppProvider.SendResult result = whatsApp.send(company.getId(), contact.getId(), contact.getPhone(),
                        job.getMessage(), "followup:" + job.getId());
                messageLog.record(company.getId(), contact.getId(), Direction.OUTBOUND, job.getMessage(),
                        result.providerId(), result.sentAt());
                job.markSent(result.sentAt());
                opportunities.touch(company.getId(), contact.getId(), result.sentAt());
                sent++;
            } catch (BusinessException ex) {
                log.warn("Follow-up {} não enviado: {}", job.getId(), ex.getMessage());
                skipped++;
            }
        }
        return new DispatchReport(sent, cancelled, skipped);
    }
}
