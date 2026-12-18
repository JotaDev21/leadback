package dev.jotadev.leadback.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio injetável. Regras que dependem de "agora" (tarefa vencida, expiração de token)
 * recebem o {@link Clock} em vez de chamar {@code Instant.now()} direto, o que deixa os testes determinísticos.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
