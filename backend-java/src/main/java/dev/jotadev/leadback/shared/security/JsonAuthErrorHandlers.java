package dev.jotadev.leadback.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.jotadev.leadback.shared.error.ApiError;
import dev.jotadev.leadback.shared.error.ApiErrorFactory;
import dev.jotadev.leadback.shared.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** 401 e 403 do Spring Security no mesmo formato {@link ApiError} do resto da API. */
@Component
public class JsonAuthErrorHandlers {

    private final ApiErrorFactory errors;
    private final ObjectMapper mapper;

    public JsonAuthErrorHandlers(ApiErrorFactory errors, ObjectMapper mapper) {
        this.errors = errors;
        this.mapper = mapper;
    }

    public AuthenticationEntryPoint entryPoint() {
        return (request, response, ex) -> write(response, errors.create(ErrorCode.UNAUTHORIZED,
                "Token ausente, inválido ou expirado.", request));
    }

    public AccessDeniedHandler accessDenied() {
        return (request, response, ex) -> write(response, errors.create(ErrorCode.FORBIDDEN,
                "Seu perfil não tem permissão para esta operação.", request));
    }

    private void write(HttpServletResponse response, ApiError body) throws IOException {
        response.setStatus(body.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(), body);
    }
}
