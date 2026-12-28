package edu.sst.campusequipmentlending.validation;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * Base class for PATCH DTOs. Jackson calls a setter for every property present in the JSON body
 * (including explicit {@code null}), but never for omitted properties. Setters report their value
 * here so explicit {@code null} can be rejected while omitted fields are preserved.
 */
public abstract class PatchRequest {

    private final Set<String> explicitNullFields = new TreeSet<>();

    protected final void recordValue(String field, Object value) {
        if (value == null) {
            explicitNullFields.add(field);
        } else {
            explicitNullFields.remove(field);
        }
    }

    /** Names of properties that were supplied with an explicit JSON {@code null}. */
    public final Set<String> explicitNullFields() {
        return Collections.unmodifiableSet(explicitNullFields);
    }
}
