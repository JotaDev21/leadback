package dev.jotadev.leadback.opportunity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import dev.jotadev.leadback.shared.enums.CodedEnum;
import dev.jotadev.leadback.shared.enums.CodedEnumConverter;

/** Situação da oportunidade: aberta, recuperada (virou venda/retomada) ou ignorada. */
public enum OpportunityStatus implements CodedEnum {
    OPEN,
    RECOVERED,
    IGNORED;

    @JsonValue
    @Override
    public String code() {
        return CodedEnum.super.code();
    }

    @JsonCreator
    public static OpportunityStatus from(String code) {
        return CodedEnum.parse(OpportunityStatus.class, code);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends CodedEnumConverter<OpportunityStatus> {
        public DbConverter() {
            super(OpportunityStatus.class);
        }
    }
}
