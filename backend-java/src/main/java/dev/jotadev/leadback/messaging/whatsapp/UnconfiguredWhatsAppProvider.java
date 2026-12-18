package dev.jotadev.leadback.messaging.whatsapp;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import java.util.UUID;

/** Usado com {@code WHATSAPP_PROVIDER=none}: recusa qualquer envio, como no painel sem provedor. */
public class UnconfiguredWhatsAppProvider implements WhatsAppProvider {

    @Override
    public SendResult send(UUID companyId, UUID contactId, String phone, String text, String idempotencyKey) {
        throw new BusinessException(ErrorCode.WHATSAPP_PROVIDER_ERROR,
                "Configure um provedor oficial de WhatsApp antes de ativar os envios.");
    }
}
