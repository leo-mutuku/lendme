// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class NationalIdConverter implements AttributeConverter<NationalId, String> {
    @Override public String convertToDatabaseColumn(NationalId id) { return id == null ? null : id.value(); }
    @Override public NationalId convertToEntityAttribute(String s) { return s == null ? null : new NationalId(s); }
}
