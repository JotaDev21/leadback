package dev.jotadev.leadback.opportunity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import dev.jotadev.leadback.shared.enums.CodedEnum;
import dev.jotadev.leadback.shared.enums.CodedEnumConverter;

/** Categorias do LeadBack (types.ts), com os mesmos rótulos do painel. */
public enum OpportunityCategory implements CodedEnum {
    HOT_LEAD("Lead quente"),
    QUOTE_SENT("Orçamento enviado"),
    AWAITING_REPLY("Aguardando resposta"),
    FORGOTTEN("Lead esquecido"),
    OLD_CUSTOMER("Cliente antigo"),
    FOLLOWUP_PENDING("Follow-up pendente");

    private final String label;

    OpportunityCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @JsonValue
    @Override
    public String code() {
        return CodedEnum.super.code();
    }

    @JsonCreator
    public static OpportunityCategory from(String code) {
        return CodedEnum.parse(OpportunityCategory.class, code);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends CodedEnumConverter<OpportunityCategory> {
        public DbConverter() {
            super(OpportunityCategory.class);
        }
    }
}
