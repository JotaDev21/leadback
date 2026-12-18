package dev.jotadev.leadback.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jotadev.leadback.opportunity.OpportunityCategory;
import dev.jotadev.leadback.shared.enums.CodedEnum;
import dev.jotadev.leadback.user.Role;
import org.junit.jupiter.api.Test;

class CodedEnumTest {

    @Test
    void codigoEhONomeEmMinusculo() {
        assertThat(OpportunityCategory.HOT_LEAD.code()).isEqualTo("hot_lead");
        assertThat(Role.OWNER.code()).isEqualTo("owner");
    }

    @Test
    void leituraIgnoraCaixaERecusaValorDesconhecido() {
        assertThat(CodedEnum.parse(OpportunityCategory.class, "Quote_Sent")).isEqualTo(OpportunityCategory.QUOTE_SENT);
        assertThat(CodedEnum.parse(Role.class, " ")).isNull();
        assertThatThrownBy(() -> CodedEnum.parse(Role.class, "admin"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("owner");
    }
}
