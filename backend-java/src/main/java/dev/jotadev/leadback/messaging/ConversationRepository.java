package dev.jotadev.leadback.messaging;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    Optional<Conversation> findFirstByCompanyIdAndContactIdOrderByCreatedAtAsc(UUID companyId, UUID contactId);
}
