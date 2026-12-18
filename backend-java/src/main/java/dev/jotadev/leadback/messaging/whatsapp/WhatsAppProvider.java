package dev.jotadev.leadback.messaging.whatsapp;

import java.time.Instant;
import java.util.UUID;

/**
 * Fronteira com o provedor de WhatsApp (porta de lib/integrations/whatsapp.ts). Nenhum token do
 * provedor passa pelo front; quem envia é o backend.
 */
public interface WhatsAppProvider {

    /**
     * @param idempotencyKey a mesma chave nunca gera dois envios (ex.: id do follow-up)
     */
    SendResult send(UUID companyId, UUID contactId, String phone, String text, String idempotencyKey);

    record SendResult(String providerId, Instant sentAt) {
    }
}
