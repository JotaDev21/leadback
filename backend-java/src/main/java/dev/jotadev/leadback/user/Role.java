package dev.jotadev.leadback.user;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import dev.jotadev.leadback.shared.enums.CodedEnum;
import dev.jotadev.leadback.shared.enums.CodedEnumConverter;

/**
 * Mesmos papéis do LeadBack. {@code owner} configura a empresa, as regras de automação e a equipe;
 * {@code member} trabalha contatos, oportunidades e follow-ups da empresa inteira.
 */
public enum Role implements CodedEnum {
    OWNER,
    MEMBER;

    @JsonValue
    @Override
    public String code() {
        return CodedEnum.super.code();
    }

    @JsonCreator
    public static Role from(String code) {
        return CodedEnum.parse(Role.class, code);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends CodedEnumConverter<Role> {
        public DbConverter() {
            super(Role.class);
        }
    }
}
