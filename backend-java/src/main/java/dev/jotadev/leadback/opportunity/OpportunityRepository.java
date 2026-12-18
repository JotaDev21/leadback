package dev.jotadev.leadback.opportunity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface OpportunityRepository extends JpaRepository<Opportunity, UUID> {

    Optional<Opportunity> findByIdAndCompanyId(UUID id, UUID companyId);

    Optional<Opportunity> findByCompanyIdAndContactIdAndStatus(UUID companyId, UUID contactId, OpportunityStatus status);

    boolean existsByCompanyIdAndContactIdAndStatusAndIdNot(UUID companyId, UUID contactId, OpportunityStatus status,
                                                          UUID id);

    @Query("""
            select o from Opportunity o
            where o.companyId = :companyId
              and (:status is null or o.status = :status)
              and (:category is null or o.category = :category)
            """)
    Page<Opportunity> search(UUID companyId, OpportunityStatus status, OpportunityCategory category, Pageable pageable);

    @Query("""
            select o from Opportunity o
            where o.companyId = :companyId
              and o.status = dev.jotadev.leadback.opportunity.OpportunityStatus.RECOVERED
              and o.recoveredAt >= :since
            """)
    List<Opportunity> recoveredSince(UUID companyId, Instant since);

    /** Mesmo efeito do painel ao enviar mensagem: todas as oportunidades do contato registram a interação. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Opportunity o set o.lastInteraction = :at where o.companyId = :companyId and o.contactId = :contactId")
    int touch(UUID companyId, UUID contactId, Instant at);
}
