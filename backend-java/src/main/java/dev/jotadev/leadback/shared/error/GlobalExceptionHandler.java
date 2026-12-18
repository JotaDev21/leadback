package dev.jotadev.leadback.shared.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ApiErrorFactory errors;

    public GlobalExceptionHandler(ApiErrorFactory errors) {
        this.errors = errors;
    }

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ApiError> business(BusinessException ex, HttpServletRequest req) {
        log.info("Regra de negócio barrou a requisição: code={} message={}", ex.code(), ex.getMessage());
        return respond(errors.create(ex.code(), ex.getMessage(), req));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<ApiError.FieldViolation> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiError.FieldViolation(snakeCase(fe.getField()), fe.getDefaultMessage()))
                .toList();
        return respond(errors.create(ErrorCode.VALIDATION_ERROR, "Dados inválidos na requisição.", req, details));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> invalidParams(HandlerMethodValidationException ex, HttpServletRequest req) {
        List<ApiError.FieldViolation> details = ex.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream()
                        .map(e -> new ApiError.FieldViolation(
                                r.getMethodParameter().getParameterName(), e.getDefaultMessage())))
                .toList();
        return respond(errors.create(ErrorCode.VALIDATION_ERROR, "Parâmetros inválidos.", req, details));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiError> constraint(ConstraintViolationException ex, HttpServletRequest req) {
        List<ApiError.FieldViolation> details = ex.getConstraintViolations().stream()
                .map(v -> new ApiError.FieldViolation(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return respond(errors.create(ErrorCode.VALIDATION_ERROR, "Parâmetros inválidos.", req, details));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ResponseEntity<ApiError> malformed(Exception ex, HttpServletRequest req) {
        log.debug("Requisição malformada em {}: {}", req.getRequestURI(), ex.getMessage());
        String message = switch (ex) {
            case MethodArgumentTypeMismatchException m -> "Valor inválido para o parâmetro '" + m.getName() + "'.";
            case MissingServletRequestParameterException m -> "Parâmetro obrigatório ausente: " + m.getParameterName();
            default -> "Corpo da requisição ilegível ou com valor inválido.";
        };
        return respond(errors.create(ErrorCode.MALFORMED_REQUEST, message, req));
    }

    @ExceptionHandler(PropertyReferenceException.class)
    ResponseEntity<ApiError> invalidSort(PropertyReferenceException ex, HttpServletRequest req) {
        return respond(errors.create(ErrorCode.MALFORMED_REQUEST,
                "Campo de ordenação inválido: " + ex.getPropertyName(), req));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> denied(AccessDeniedException ex, HttpServletRequest req) {
        return respond(errors.create(ErrorCode.FORBIDDEN, "Seu perfil não tem permissão para esta operação.", req));
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<ApiError> optimisticLock(ObjectOptimisticLockingFailureException ex, HttpServletRequest req) {
        return respond(errors.create(ErrorCode.CONCURRENT_MODIFICATION,
                "O registro foi alterado por outra pessoa. Recarregue e tente de novo.", req));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> integrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        log.warn("Violação de integridade não tratada pela regra de negócio", ex);
        return respond(errors.create(ErrorCode.DATA_CONFLICT, "Operação conflita com dados existentes.", req));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> noResource(NoResourceFoundException ex, HttpServletRequest req) {
        return respond(errors.create(ErrorCode.NOT_FOUND, "Rota não encontrada.", req));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> method(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        return respond(errors.create(ErrorCode.METHOD_NOT_ALLOWED, "Método HTTP não suportado nesta rota.", req));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception ex, HttpServletRequest req) {
        log.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), ex);
        return respond(errors.create(ErrorCode.INTERNAL_ERROR, "Erro interno. Use o requestId para rastrear.", req));
    }

    /** Os campos trafegam em snake_case no JSON; o detalhe de validação usa o mesmo nome. */
    static String snakeCase(String field) {
        return field.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
    }

    private static ResponseEntity<ApiError> respond(ApiError body) {
        return ResponseEntity.status(body.status()).body(body);
    }
}
