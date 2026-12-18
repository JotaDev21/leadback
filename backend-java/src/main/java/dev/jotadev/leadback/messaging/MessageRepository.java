package dev.jotadev.leadback.messaging;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByCompanyIdAndContactIdOrderByCreatedAtAsc(UUID companyId, UUID contactId);

    Page<Message> findByCompanyIdAndContactId(UUID companyId, UUID contactId, Pageable pageable);

    Page<Message> findByCompanyId(UUID companyId, Pageable pageable);

    Optional<Message> findByProviderId(String providerId);

    /** Última resposta do cliente: o worker não manda follow-up para quem respondeu depois do agendamento. */
    @Query("""
            select max(m.createdAt) from Message m
            where m.companyId = :companyId and m.contactId = :contactId
              and m.direction = dev.jotadev.leadback.messaging.Direction.INBOUND
            """)
    Optional<Instant> latestInboundAt(UUID companyId, UUID contactId);
}
