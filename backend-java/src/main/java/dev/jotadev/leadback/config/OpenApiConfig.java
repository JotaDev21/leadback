package dev.jotadev.leadback.config;

import dev.jotadev.leadback.shared.error.ApiError;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    static {
        // O usuário autenticado vem do token, não é parâmetro da requisição.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(AuthenticatedUser.class);
    }

    @Bean
    public OpenAPI leadbackOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("LeadBack API")
                        .version("v1")
                        .description("""
                                API do LeadBack, CRM para organizar leads e atendimento.
                                Para testar: chame `POST /api/auth/register` ou `POST /api/auth/login`,
                                copie o `accessToken` e cole em **Authorize**."""))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** Documenta o formato {@link ApiError} nas respostas de erro de todas as operações. */
    @Bean
    public OpenApiCustomizer standardErrorResponses() {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("400", "Requisição inválida (validação ou formato)");
        errors.put("401", "Token ausente, inválido ou expirado");
        errors.put("403", "Perfil sem permissão");
        errors.put("404", "Não existe ou não pertence à sua organização/carteira");
        errors.put("409", "Conflito: duplicidade ou edição concorrente");
        errors.put("422", "Regra de negócio violada");
        return openApi -> {
            ModelConverters.getInstance().readAll(ApiError.class).forEach(openApi.getComponents()::addSchemas);
            Schema<?> ref = new Schema<>().$ref("#/components/schemas/ApiError");
            Content content = new Content().addMediaType("application/json", new MediaType().schema(ref));
            openApi.getPaths().values().forEach(path -> path.readOperations().forEach(op ->
                    errors.forEach((code, description) -> op.getResponses()
                            .putIfAbsent(code, new ApiResponse().description(description).content(content)))));
        };
    }
}
