package dev.jotadev.leadback.followup;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import dev.jotadev.leadback.shared.enums.CodedEnum;
import dev.jotadev.leadback.shared.enums.CodedEnumConverter;

public enum FollowupStatus implements CodedEnum {
    SCHEDULED,
    SENT,
    CANCELLED;

    @JsonValue
    @Override
    public String code() {
        return CodedEnum.super.code();
    }

    @JsonCreator
    public static FollowupStatus from(String code) {
        return CodedEnum.parse(FollowupStatus.class, code);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends CodedEnumConverter<FollowupStatus> {
        public DbConverter() {
            super(FollowupStatus.class);
        }
    }
}
