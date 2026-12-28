package edu.sst.campusequipmentlending.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

/**
 * Rejects JSON numbers and booleans sent for text fields (for example {@code "deskName": 12345})
 * so wrong value types become 400 Bad Request instead of being silently converted. The reverse
 * direction (text for numbers, decimals for integer IDs) is disabled in application.properties.
 */
@Configuration
public class JsonStrictnessConfig {

    @Bean
    JsonMapperBuilderCustomizer rejectScalarToTextCoercion() {
        return builder -> builder.withCoercionConfig(LogicalType.Textual, config -> config
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
    }
}
