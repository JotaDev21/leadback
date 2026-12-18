package dev.jotadev.leadback.company;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jotadev.leadback.shared.error.BusinessException;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class CompanyTest {

    @Test
    void nomeVazioViraNomePadrao() {
        assertThat(Company.named("  ").getName()).isEqualTo(Company.DEFAULT_NAME);
        assertThat(Company.named(null).getName()).isEqualTo(Company.DEFAULT_NAME);
    }

    @Test
    void fimDoExpedienteDeveSerDepoisDoInicio() {
        Company c = Company.named("Estúdio");
        assertThatThrownBy(() -> c.updateProfile("Estúdio", null, LocalTime.of(18, 0), LocalTime.of(9, 0),
                "America/Sao_Paulo", BigDecimal.TEN, 1))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("depois do início");
    }

    @Test
    void fusoInvalidoEhRecusado() {
        Company c = Company.named("Estúdio");
        assertThatThrownBy(() -> c.updateProfile("Estúdio", null, LocalTime.of(9, 0), LocalTime.of(18, 0),
                "Marte/Base", BigDecimal.TEN, 1))
                .isInstanceOf(BusinessException.class);
    }
}
