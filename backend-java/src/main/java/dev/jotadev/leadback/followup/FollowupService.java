package dev.jotadev.leadback.followup;

import dev.jotadev.leadback.company.CompanyService;
import dev.jotadev.leadback.contact.ContactService;
import dev.jotadev.leadback.followup.dto.CreateFollowupRequest;
import dev.jotadev.leadback.followup.dto.FollowupResponse;
import dev.jotadev.leadback.followup.dto.UpdateFollowupRequest;
import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import dev.jotadev.leadback.shared.error.NotFoundException;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.shared.web.PageResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Equivale à policy followups_access: a empresa inteira agenda, edita e cancela. */
@Service
public class FollowupService {

    private static final Logger log = LoggerFactory.getLogger(FollowupService.class);

    private final FollowupRepository followups;
    private final ContactService contactService;
    private final CompanyService companyService;
    private final Clock clock;

    public FollowupService(FollowupRepository followups, ContactService contactService, CompanyService companyService,
                           Clock clock) {
        this.followups = followups;
        this.contactService = contactService;
        this.companyService = companyService;
        this.clock = clock;
    }

    @Transactional
    public FollowupResponse create(AuthenticatedUser me, UUID contactId, CreateFollowupRequest request) {
        contactService.require(me, contactId);
        Instant now = Instant.now(clock);
        Instant when = resolveSchedule(me, request, now);
        Followup f = followups.save(Followup.scheduled(me.companyId(), contactId, request.message(), when, now));
        log.info("Follow-up agendado: followupId={} contactId={} scheduledAt={}", f.getId(), contactId, when);
        return FollowupResponse.from(f, now);
    }

    @Transactional(readOnly = true)
    public PageResponse<FollowupResponse> list(AuthenticatedUser me, FollowupStatus status, UUID contactId, int page,
                                               int size) {
        Instant now = Instant.now(clock);
        return PageResponse.of(followups.search(me.companyId(), status, contactId,
                PageRequest.of(page, size, Sort.by("scheduledAt"))), f -> FollowupResponse.from(f, now));
    }

    /** Agendados com horário já passado que não saíram (ex.: WhatsApp desconectado). */
    @Transactional(readOnly = true)
    public PageResponse<FollowupResponse> overdue(AuthenticatedUser me, int page, int size) {
        Instant now = Instant.now(clock);
        return PageResponse.of(followups.overdue(me.companyId(), now, PageRequest.of(page, size, Sort.by("scheduledAt"))),
                f -> FollowupResponse.from(f, now));
    }

    @Transactional
    public FollowupResponse update(AuthenticatedUser me, UUID id, UpdateFollowupRequest request) {
        Instant now = Instant.now(clock);
        requireFuture(request.scheduledAt(), now);
        Followup f = require(me, id);
        f.reschedule(request.message(), request.scheduledAt());
        return FollowupResponse.from(followups.saveAndFlush(f), now);
    }

    @Transactional
    public FollowupResponse cancel(AuthenticatedUser me, UUID id) {
        Followup f = require(me, id);
        f.cancel();
        log.info("Follow-up cancelado manualmente: followupId={} por userId={}", id, me.userId());
        return FollowupResponse.from(followups.saveAndFlush(f), Instant.now(clock));
    }

    private Instant resolveSchedule(AuthenticatedUser me, CreateFollowupRequest r, Instant now) {
        if ((r.scheduledAt() == null) == (r.delayHours() == null)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Informe scheduled_at ou delay_hours (um dos dois).");
        }
        if (r.delayHours() != null) {
            return companyService.current(me).businessHours().nextBusinessTime(now, Duration.ofHours(r.delayHours()));
        }
        requireFuture(r.scheduledAt(), now);
        return r.scheduledAt();
    }

    private static void requireFuture(Instant when, Instant now) {
        if (!when.isAfter(now)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Escolha um horário no futuro.");
        }
    }

    private Followup require(AuthenticatedUser me, UUID id) {
        return followups.findByIdAndCompanyId(id, me.companyId())
                .orElseThrow(() -> new NotFoundException("Follow-up", id));
    }
}
