package dev.jotadev.leadback.messaging.whatsapp;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Envio simulado, como o "Simular envio" da demo. Não sai nada para a rede; o id gerado depende só da
 * chave de idempotência, então repetir o envio devolve o mesmo id.
 */
public class SimulatedWhatsAppProvider implements WhatsAppProvider {

    private static final Logger log = LoggerFactory.getLogger(SimulatedWhatsAppProvider.class);

    private final Clock clock;

    public SimulatedWhatsAppProvider(Clock clock) {
        this.clock = clock;
    }

    @Override
    public SendResult send(UUID companyId, UUID contactId, String phone, String text, String idempotencyKey) {
        String providerId = "sim-" + UUID.nameUUIDFromBytes(idempotencyKey.getBytes(StandardCharsets.UTF_8));
        log.info("WhatsApp simulado: companyId={} contactId={} providerId={}", companyId, contactId, providerId);
        return new SendResult(providerId, Instant.now(clock));
    }
}
