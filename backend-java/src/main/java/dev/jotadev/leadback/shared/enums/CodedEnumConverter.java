package dev.jotadev.leadback.shared.enums;

import jakarta.persistence.AttributeConverter;

/** Grava o código minúsculo do enum, casando com os CHECKs das migrações. */
public abstract class CodedEnumConverter<E extends Enum<E> & CodedEnum> implements AttributeConverter<E, String> {

    private final Class<E> type;

    protected CodedEnumConverter(Class<E> type) {
        this.type = type;
    }

    @Override
    public String convertToDatabaseColumn(E value) {
        return value == null ? null : value.code();
    }

    @Override
    public E convertToEntityAttribute(String code) {
        return CodedEnum.parse(type, code);
    }
}
