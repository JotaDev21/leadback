package dev.jotadev.leadback.shared.enums;

import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.converter.ConverterFactory;

/** Permite {@code ?status=open} e {@code ?category=hot_lead} em query string. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class StringToCodedEnumConverterFactory implements ConverterFactory<String, Enum> {

    @Override
    public <T extends Enum> Converter<String, T> getConverter(Class<T> targetType) {
        if (!CodedEnum.class.isAssignableFrom(targetType)) {
            return source -> (T) Enum.valueOf(targetType, source.trim());
        }
        return source -> (T) CodedEnum.parse((Class) targetType, source);
    }
}
