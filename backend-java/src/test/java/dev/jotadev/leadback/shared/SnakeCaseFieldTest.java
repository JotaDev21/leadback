package dev.jotadev.leadback.shared;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jotadev.leadback.shared.error.GlobalExceptionHandlerAccess;
import org.junit.jupiter.api.Test;

class SnakeCaseFieldTest {

    @Test
    void campoDoErroUsaOMesmoNomeDoJson() {
        assertThat(GlobalExceptionHandlerAccess.snakeCase("scheduledAt")).isEqualTo("scheduled_at");
        assertThat(GlobalExceptionHandlerAccess.snakeCase("businessEnd")).isEqualTo("business_end");
        assertThat(GlobalExceptionHandlerAccess.snakeCase("name")).isEqualTo("name");
    }
}
