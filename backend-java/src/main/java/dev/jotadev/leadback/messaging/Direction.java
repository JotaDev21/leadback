package dev.jotadev.leadback.messaging;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import dev.jotadev.leadback.shared.enums.CodedEnum;
import dev.jotadev.leadback.shared.enums.CodedEnumConverter;

public enum Direction implements CodedEnum {
    /** Do cliente para a empresa. */
    INBOUND,
    /** Da empresa para o cliente. */
    OUTBOUND;

    @JsonValue
    @Override
    public String code() {
        return CodedEnum.super.code();
    }

    @JsonCreator
    public static Direction from(String code) {
        return CodedEnum.parse(Direction.class, code);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends CodedEnumConverter<Direction> {
        public DbConverter() {
            super(Direction.class);
        }
    }
}
