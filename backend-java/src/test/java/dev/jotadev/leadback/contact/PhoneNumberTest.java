package dev.jotadev.leadback.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jotadev.leadback.shared.error.BusinessException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumberTest {

    @ParameterizedTest
    @ValueSource(strings = {"+55 11 98765-0000", "(11) 98765-0000", "11987650000", "5511987650000"})
    void formatosDiferentesDoMesmoNumeroViramUmSo(String raw) {
        assertThat(PhoneNumber.normalize(raw)).isEqualTo("+5511987650000");
    }

    @ParameterizedTest
    @ValueSource(strings = {"(41) 3333-4444"})
    void fixoComDezDigitosTambemValida(String raw) {
        assertThat(PhoneNumber.normalize(raw)).isEqualTo("+554133334444");
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "abc", "+1 415 555 0100", "", "119876500001234"})
    void numeroInvalidoEhRecusado(String raw) {
        assertThatThrownBy(() -> PhoneNumber.normalize(raw)).isInstanceOf(BusinessException.class);
    }
}
