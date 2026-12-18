package dev.jotadev.leadback.outreach;

import dev.jotadev.leadback.company.AutomationRuleRepository;
import dev.jotadev.leadback.company.BusinessHours;
import dev.jotadev.leadback.company.Company;
import dev.jotadev.leadback.company.CompanyService;
import dev.jotadev.leadback.contact.Contact;
import dev.jotadev.leadback.contact.ContactService;
import dev.jotadev.leadback.followup.Followup;
import dev.jotadev.leadback.followup.FollowupRepository;
import dev.jotadev.leadback.followup.dto.FollowupResponse;
import dev.jotadev.leadback.messaging.Direction;
import dev.jotadev.leadback.messaging.Message;
import dev.jotadev.leadback.messaging.MessageLog;
import dev.jotadev.leadback.messaging.MessageRepository;
import dev.jotadev.leadback.messaging.dto.MessageResponse;
import dev.jotadev.leadback.messaging.whatsapp.WhatsAppProvider;
import dev.jotadev.leadback.opportunity.OpportunityRepository;
import dev.jotadev.leadback.outreach.dto.InboundMessageRequest;
import dev.jotadev.leadback.outreach.dto.InboundResult;
import dev.jotadev.leadback.outreach.dto.SendMessageRequest;
import dev.jotadev.leadback.outreach.dto.SendResult;
import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Os dois lados da conversa. Junta mensagens, follow-ups e oportunidades numa transação, que no
 * LeadBack em Next.js eram vários inserts soltos feitos pelo navegador.
 */
@Service
public class OutreachService {

    private static final Logger log = LoggerFactory.getLogger(OutreachService.class);

    private final ContactService contactService;
    private final CompanyService companyService;
    private final MessageLog messageLog;
    private final MessageRepository messages;
    private final FollowupRepository followups;
    private final AutomationRuleRepository rules;
    private final OpportunityRepository opportunities;
    private final WhatsAppProvider whatsApp;
    private final Clock clock;

    public OutreachService(ContactService contactService, CompanyService companyService, MessageLog messageLog,
                           MessageRepository messages, FollowupRepository followups, AutomationRuleRepository rules,
                           OpportunityRepository opportunities, WhatsAppProvider whatsApp, Clock clock) {
        this.contactService = contactService;
        this.companyService = companyService;
        this.messageLog = messageLog;
        this.messages = messages;
        this.followups = followups;
        this.rules = rules;
        this.opportunities = opportunities;
        this.whatsApp = whatsApp;
        this.clock = clock;
    }

    /**
     * Mesma sequência do {@code sendDemo} do painel: envia, cancela os agendados do contato, registra o
     * envio como follow-up "sent" e agenda um retorno para cada regra ligada, no horário comercial.
     */
    @Transactional
    public SendResult send(AuthenticatedUser me, UUID contactId, SendMessageRequest request) {
        Contact contact = contactService.require(me, contactId);
        Company company = companyService.current(me);
        if (!company.isWhatsappConnected()) {
            throw new BusinessException(ErrorCode.WHATSAPP_NOT_CONNECTED,
                    "Conecte o WhatsApp da empresa antes de enviar mensagens.");
        }
        String body = request.body().trim();
        Instant now = Instant.now(clock);
        WhatsAppProvider.SendResult sent = whatsApp.send(company.getId(), contactId, contact.getPhone(), body,
                "manual:" + UUID.randomUUID());
        Message message = messageLog.record(company.getId(), contactId, Direction.OUTBOUND, body, sent.providerId(),
                sent.sentAt());

        int cancelled = followups.cancelScheduledCreatedUpTo(company.getId(), contactId, now);
        followups.save(Followup.alreadySent(company.getId(), contactId, body, sent.sentAt()));

        BusinessHours hours = company.businessHours();
        List<Followup> scheduled = rules.findByCompanyIdAndEnabledTrueOrderByDelayHoursAsc(company.getId()).stream()
                .map(rule -> Followup.scheduled(company.getId(), contactId, body,
                        hours.nextBusinessTime(now, rule.delay()), now))
                .map(followups::save)
                .toList();
        opportunities.touch(company.getId(), contactId, sent.sentAt());

        log.info("Mensagem enviada: contactId={} cancelados={} agendados={}", contactId, cancelled, scheduled.size());
        return new SendResult(MessageResponse.from(message), cancelled,
                scheduled.stream().map(f -> FollowupResponse.from(f, now)).toList());
    }

    /**
     * Resposta do cliente. Faz o que o trigger cancel_followups_on_reply fazia: cancela os follow-ups
     * agendados que já existiam quando a mensagem chegou. Webhook repetido (mesmo provider_id) não grava de novo.
     */
    @Transactional
    public InboundResult receive(AuthenticatedUser me, UUID contactId, InboundMessageRequest request) {
        contactService.require(me, contactId);
        String providerId = request.providerId() == null || request.providerId().isBlank()
                ? null : request.providerId().trim();
        if (providerId != null) {
            Optional<Message> existing = messages.findByProviderId(providerId);
            if (existing.isPresent()) {
                Message m = existing.get();
                if (!m.getCompanyId().equals(me.companyId()) || !m.getContactId().equals(contactId)) {
                    throw new BusinessException(ErrorCode.DATA_CONFLICT, "provider_id já usado em outra conversa.");
                }
                return new InboundResult(MessageResponse.from(m), true, 0);
            }
        }
        Instant now = Instant.now(clock);
        Instant receivedAt = request.receivedAt() == null ? now : request.receivedAt();
        if (receivedAt.isAfter(now)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "received_at não pode estar no futuro.");
        }
        Message message = messageLog.record(me.companyId(), contactId, Direction.INBOUND, request.body().trim(),
                providerId, receivedAt);
        int cancelled = followups.cancelScheduledCreatedUpTo(me.companyId(), contactId, receivedAt);
        opportunities.touch(me.companyId(), contactId, receivedAt);
        log.info("Mensagem recebida: contactId={} followups_cancelados={}", contactId, cancelled);
        return new InboundResult(MessageResponse.from(message), false, cancelled);
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> conversation(AuthenticatedUser me, UUID contactId, int page, int size) {
        contactService.require(me, contactId);
        return PageResponse.of(messages.findByCompanyIdAndContactId(me.companyId(), contactId,
                PageRequest.of(page, size, Sort.by("createdAt"))), MessageResponse::from);
    }

    /** Todas as conversas da empresa, para o painel montar a tela sem uma chamada por contato. */
    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> companyMessages(AuthenticatedUser me, int page, int size) {
        return PageResponse.of(messages.findByCompanyId(me.companyId(),
                PageRequest.of(page, size, Sort.by("createdAt", "id"))), MessageResponse::from);
    }
}
