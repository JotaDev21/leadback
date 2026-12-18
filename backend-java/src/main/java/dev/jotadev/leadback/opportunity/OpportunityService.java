package dev.jotadev.leadback.opportunity;

import dev.jotadev.leadback.company.Company;
import dev.jotadev.leadback.company.CompanyService;
import dev.jotadev.leadback.contact.Contact;
import dev.jotadev.leadback.contact.ContactRepository;
import dev.jotadev.leadback.contact.ContactService;
import dev.jotadev.leadback.messaging.Message;
import dev.jotadev.leadback.messaging.MessageRepository;
import dev.jotadev.leadback.opportunity.dto.AnalysisResponse;
import dev.jotadev.leadback.opportunity.dto.OpportunityResponse;
import dev.jotadev.leadback.opportunity.dto.RecoveredSummaryResponse;
import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.shared.error.NotFoundException;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Equivale às policies opportunities_read/edit: a empresa inteira vê e atualiza as oportunidades. */
@Service
public class OpportunityService {

    private static final Logger log = LoggerFactory.getLogger(OpportunityService.class);

    private final OpportunityRepository opportunities;
    private final ContactService contactService;
    private final ContactRepository contacts;
    private final MessageRepository messages;
    private final CompanyService companyService;
    private final OpportunityClassifier classifier;
    private final Clock clock;

    public OpportunityService(OpportunityRepository opportunities, ContactService contactService,
                              ContactRepository contacts, MessageRepository messages, CompanyService companyService,
                              OpportunityClassifier classifier, Clock clock) {
        this.opportunities = opportunities;
        this.contactService = contactService;
        this.contacts = contacts;
        this.messages = messages;
        this.companyService = companyService;
        this.classifier = classifier;
        this.clock = clock;
    }

    /** Analisa a conversa do contato e cria ou atualiza a oportunidade aberta dele. */
    @Transactional
    public AnalysisResponse analyze(AuthenticatedUser me, UUID contactId) {
        Contact contact = contactService.require(me, contactId);
        List<Message> conversation = messages.findByCompanyIdAndContactIdOrderByCreatedAtAsc(me.companyId(), contactId);
        if (conversation.isEmpty()) {
            throw new BusinessException(ErrorCode.NOTHING_TO_ANALYZE, "Este contato ainda não tem mensagens.");
        }
        Company company = companyService.current(me);
        Instant now = Instant.now(clock);
        Classification result = classifier.analyze(conversation, contact.getName(), company.getAverageTicket(), now);
        Instant lastInteraction = conversation.getLast().getCreatedAt();

        Opportunity opportunity = opportunities
                .findByCompanyIdAndContactIdAndStatus(me.companyId(), contactId, OpportunityStatus.OPEN)
                .map(open -> {
                    open.reclassify(result, lastInteraction);
                    return open;
                })
                .orElseGet(() -> Opportunity.open(me.companyId(), contactId, result, lastInteraction, now));
        opportunity = opportunities.saveAndFlush(opportunity);
        log.info("Conversa analisada: contactId={} category={} score={}", contactId, result.category().code(),
                result.score());
        return new AnalysisResponse(OpportunityResponse.from(opportunity, contact), result.suggestedFollowup());
    }

    @Transactional(readOnly = true)
    public PageResponse<OpportunityResponse> list(AuthenticatedUser me, OpportunityStatus status,
                                                  OpportunityCategory category, int page, int size) {
        Sort sort = Sort.by(Sort.Order.desc("score"), Sort.Order.desc("lastInteraction"));
        Page<Opportunity> result = opportunities.search(me.companyId(), status, category, PageRequest.of(page, size, sort));
        Map<UUID, Contact> byId = contacts.findByCompanyIdAndIdIn(me.companyId(),
                        result.getContent().stream().map(Opportunity::getContactId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Contact::getId, Function.identity()));
        return PageResponse.of(result, o -> OpportunityResponse.from(o, byId.get(o.getContactId())));
    }

    @Transactional(readOnly = true)
    public OpportunityResponse get(AuthenticatedUser me, UUID id) {
        Opportunity o = require(me, id);
        return OpportunityResponse.from(o, contacts.findById(o.getContactId()).orElse(null));
    }

    @Transactional
    public OpportunityResponse changeStatus(AuthenticatedUser me, UUID id, OpportunityStatus target) {
        Opportunity o = require(me, id);
        if (target == OpportunityStatus.OPEN && opportunities.existsByCompanyIdAndContactIdAndStatusAndIdNot(
                me.companyId(), o.getContactId(), OpportunityStatus.OPEN, o.getId())) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Este contato já tem outra oportunidade aberta.");
        }
        OpportunityStatus previous = o.getStatus();
        o.changeStatus(target, Instant.now(clock));
        opportunities.saveAndFlush(o);
        log.info("Oportunidade {}: {} -> {} por userId={}", id, previous.code(), target.code(), me.userId());
        return OpportunityResponse.from(o, contacts.findById(o.getContactId()).orElse(null));
    }

    /** Janelas de 24h contadas a partir de agora - N dias, como o gráfico do painel. */
    @Transactional(readOnly = true)
    public RecoveredSummaryResponse recoveredSummary(AuthenticatedUser me, int days) {
        Instant start = Instant.now(clock).minus(Duration.ofDays(days));
        List<Opportunity> recovered = opportunities.recoveredSince(me.companyId(), start);
        List<RecoveredSummaryResponse.Day> daily = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            Instant from = start.plus(Duration.ofDays(i));
            Instant to = from.plus(Duration.ofDays(1));
            // A última janela vai até o fim: o banco arredonda para microssegundos e o recovered_at de
            // "agora mesmo" pode cair uma fração depois do now, sumindo do dia mas não do total.
            boolean last = i == days - 1;
            List<Opportunity> inDay = recovered.stream()
                    .filter(o -> !o.getRecoveredAt().isBefore(from)
                            && (last || o.getRecoveredAt().isBefore(to)))
                    .toList();
            daily.add(new RecoveredSummaryResponse.Day(from, inDay.size(), sum(inDay)));
        }
        return new RecoveredSummaryResponse(days, recovered.size(), sum(recovered), daily);
    }

    private Opportunity require(AuthenticatedUser me, UUID id) {
        return opportunities.findByIdAndCompanyId(id, me.companyId())
                .orElseThrow(() -> new NotFoundException("Oportunidade", id));
    }

    private static BigDecimal sum(List<Opportunity> list) {
        return list.stream().map(Opportunity::getEstimatedValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
