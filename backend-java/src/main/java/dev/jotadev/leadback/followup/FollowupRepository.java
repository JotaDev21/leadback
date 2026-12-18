package dev.jotadev.leadback.followup;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface FollowupRepository extends JpaRepository<Followup, UUID> {

    Optional<Followup> findByIdAndCompanyId(UUID id, UUID companyId);

    @Query("""
            select f from Followup f
            where f.companyId = :companyId
              and (:status is null or f.status = :status)
              and (:contactId is null or f.contactId = :contactId)
            """)
    Page<Followup> search(UUID companyId, FollowupStatus status, UUID contactId, Pageable pageable);

    @Query("""
            select f from Followup f
            where f.companyId = :companyId
              and f.status = dev.jotadev.leadback.followup.FollowupStatus.SCHEDULED
              and f.scheduledAt < :now
            """)
    Page<Followup> overdue(UUID companyId, Instant now, Pageable pageable);

    /**
     * Mesma regra do trigger cancel_followups_on_reply: cancela os agendados do contato que já existiam
     * no momento da mensagem. Webhook fora de ordem não cancela follow-up criado depois dele.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Followup f set f.status = dev.jotadev.leadback.followup.FollowupStatus.CANCELLED,
                                  f.version = f.version + 1
            where f.companyId = :companyId and f.contactId = :contactId
              and f.status = dev.jotadev.leadback.followup.FollowupStatus.SCHEDULED
              and f.createdAt <= :until
            """)
    int cancelScheduledCreatedUpTo(UUID companyId, UUID contactId, Instant until);

    /**
     * Reserva o lote de follow-ups vencidos. {@code SKIP LOCKED} deixa várias instâncias do worker rodarem
     * em paralelo sem pegar o mesmo envio duas vezes.
     */
    @Query(value = """
            select * from followups
            where status = 'scheduled' and scheduled_at <= :now
              and (cast(:companyId as uuid) is null or company_id = :companyId)
            order by scheduled_at
            limit :limit
            for update skip locked
            """, nativeQuery = true)
    List<Followup> claimDue(Instant now, UUID companyId, int limit);
}
