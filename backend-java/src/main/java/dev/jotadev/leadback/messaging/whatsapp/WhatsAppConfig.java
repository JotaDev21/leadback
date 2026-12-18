package dev.jotadev.leadback.messaging.whatsapp;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WhatsAppConfig {

    /** {@code simulated} (padrão, sem rede) ou {@code none}. Um provedor oficial entraria aqui. */
    @Bean
    WhatsAppProvider whatsAppProvider(@Value("${leadback.whatsapp.provider:simulated}") String provider, Clock clock) {
        return switch (provider) {
            case "simulated" -> new SimulatedWhatsAppProvider(clock);
            case "none" -> new UnconfiguredWhatsAppProvider();
            default -> throw new IllegalStateException("WHATSAPP_PROVIDER desconhecido: " + provider);
        };
    }
}
