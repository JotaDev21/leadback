package dev.jotadev.leadback.messaging;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Grava mensagens na conversa do contato, criando a conversa na primeira mensagem. */
@Component
public class MessageLog {

    private final ConversationRepository conversations;
    private final MessageRepository messages;

    public MessageLog(ConversationRepository conversations, MessageRepository messages) {
        this.conversations = conversations;
        this.messages = messages;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Message record(UUID companyId, UUID contactId, Direction direction, String body, String providerId,
                          Instant at) {
        Conversation conversation = conversations.findFirstByCompanyIdAndContactIdOrderByCreatedAtAsc(companyId, contactId)
                .orElseGet(() -> conversations.save(new Conversation(companyId, contactId, at)));
        return messages.save(new Message(conversation, companyId, direction, body, providerId, at));
    }
}
