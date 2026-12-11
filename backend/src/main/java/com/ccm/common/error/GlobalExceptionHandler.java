package com.ccm.common.error;

import com.ccm.common.api.ErrorResponse;
import com.ccm.common.api.ErrorResponse.FieldErrorItem;
import com.ccm.common.logging.TraceIds;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.beans.TypeMismatchException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;

/**
 * 전역 예외 처리 (ARCHITECTURE 7절). 모든 오류를 API_SPEC 1.4의 {@link ErrorResponse}로 변환한다.
 * 응답에는 스택·SQL·클래스명을 포함하지 않는다.
 *
 * <p>{@code /api/**}의 프레임워크 오류(404·405·406·415)도 공통 error 형식으로 응답한다(DEC-044, API_SPEC 2절).
 * {@code /api}가 아닌 경로는 Spring 기본 처리에 맡긴다(SPA 처리 유지).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final Set<String> PAGING_FIELDS = Set.of("page", "size");

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        log.debug("업무 오류 code={}", code);
        return respond(code.getStatus(), ErrorResponse.of(code, e.getDetails()));
    }

    @ExceptionHandler(FieldValidationException.class)
    public ResponseEntity<ErrorResponse> handleFieldValidation(FieldValidationException e) {
        return respond(HttpStatus.BAD_REQUEST, ErrorResponse.validation(e.getFieldErrors()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException e) {
        List<FieldErrorItem> items = new ArrayList<>();
        for (ConstraintViolation<?> v : e.getConstraintViolations()) {
            items.add(new FieldErrorItem(lastNode(v.getPropertyPath()), v.getMessage()));
        }
        return respond(HttpStatus.BAD_REQUEST, ErrorResponse.validation(items));
    }

    /** 그 외 예기치 못한 오류: 500, traceId 응답·ERROR 로그 동일. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
        String traceId = TraceIds.current();
        log.error("처리되지 않은 오류 traceId={}", traceId, e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, ErrorResponse.internal(traceId));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (hasNonPagingBindingFailure(ex.getBindingResult().getFieldErrors())) {
            return badRequest();
        }
        return validationFailed(toFieldErrors(ex.getBindingResult()));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldErrorItem> items = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors errors) {
                if (hasNonPagingBindingFailure(errors.getFieldErrors())) {
                    return badRequest();
                }
                items.addAll(toFieldErrors(errors));
                continue;
            }
            String name = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                items.add(new FieldErrorItem(name, error.getDefaultMessage()));
            }
        }
        return validationFailed(items);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return badRequest();
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return badRequest();
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return badRequest();
    }

    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(
            ServletRequestBindingException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return badRequest();
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (!isApiRequest(request)) {
            return super.handleNoResourceFoundException(ex, headers, status, request);
        }
        return frameworkError(ErrorCode.API_NOT_FOUND, null);
    }

    @Override
    protected ResponseEntity<Object> handleNoHandlerFoundException(
            NoHandlerFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (!isApiRequest(request)) {
            return super.handleNoHandlerFoundException(ex, headers, status, request);
        }
        return frameworkError(ErrorCode.API_NOT_FOUND, null);
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        if (!isApiRequest(request)) {
            return super.handleHttpRequestMethodNotSupported(ex, headers, status, request);
        }
        // 일치하는 API가 없어 정적 리소스 핸들러(GET·HEAD만 허용)가 받은 요청은 405가 아니라 404다.
        if (isResourceHandler(request)) {
            return frameworkError(ErrorCode.API_NOT_FOUND, null);
        }
        return frameworkError(ErrorCode.METHOD_NOT_ALLOWED, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        if (!isApiRequest(request)) {
            return super.handleHttpMediaTypeNotAcceptable(ex, headers, status, request);
        }
        return frameworkError(ErrorCode.NOT_ACCEPTABLE, null);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        if (!isApiRequest(request)) {
            return super.handleHttpMediaTypeNotSupported(ex, headers, status, request);
        }
        return frameworkError(ErrorCode.UNSUPPORTED_MEDIA_TYPE, headers);
    }

    private static boolean isApiRequest(WebRequest request) {
        if (request instanceof ServletWebRequest servletRequest) {
            HttpServletRequest http = servletRequest.getRequest();
            String path = http.getRequestURI().substring(http.getContextPath().length());
            return path.equals("/api") || path.startsWith("/api/");
        }
        return false;
    }

    private static boolean isResourceHandler(WebRequest request) {
        Object handler =
                request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return handler instanceof ResourceHttpRequestHandler;
    }

    /** 응답 본문은 Accept와 무관하게 항상 JSON(1.4절 형식)으로 고정한다. */
    private static ResponseEntity<Object> frameworkError(ErrorCode code, HttpHeaders extraHeaders) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(code.getStatus());
        if (extraHeaders != null) {
            builder.headers(extraHeaders);
        }
        return builder.contentType(MediaType.APPLICATION_JSON).body(ErrorResponse.of(code));
    }

    private static ResponseEntity<Object> badRequest() {
        ErrorCode code = ErrorCode.BAD_REQUEST;
        return respondObject(code.getStatus(), ErrorResponse.of(code));
    }

    private static ResponseEntity<Object> validationFailed(List<FieldErrorItem> items) {
        return respondObject(HttpStatus.BAD_REQUEST, ErrorResponse.validation(items));
    }

    private static List<FieldErrorItem> toFieldErrors(BindingResult bindingResult) {
        List<FieldErrorItem> items = new ArrayList<>();
        for (FieldError fe : bindingResult.getFieldErrors()) {
            items.add(toItem(fe));
        }
        for (ObjectError oe : bindingResult.getGlobalErrors()) {
            items.add(new FieldErrorItem(oe.getObjectName(), reason(oe.getDefaultMessage())));
        }
        return items;
    }

    private static List<FieldErrorItem> toFieldErrors(ParameterErrors errors) {
        List<FieldErrorItem> items = new ArrayList<>();
        for (FieldError fe : errors.getFieldErrors()) {
            items.add(toItem(fe));
        }
        return items;
    }

    /**
     * 쿼리 타입 변환 실패는 {@code page}·{@code size}만 VALIDATION_FAILED(API_SPEC 1.3)이고 그 외 필드는
     * BAD_REQUEST다(API_SPEC 2절 적용 기준 표, RV-004-2). 허용값 필드(useYn 등)는 문자열로 받아 검증한다.
     */
    private static boolean hasNonPagingBindingFailure(List<FieldError> fieldErrors) {
        return fieldErrors.stream()
                .anyMatch(fe -> fe.isBindingFailure() && !PAGING_FIELDS.contains(fe.getField()));
    }

    private static FieldErrorItem toItem(FieldError fe) {
        // 타입 변환 실패(예: page=abc)는 Spring의 영문 메시지 대신 표준 문구를 사용한다.
        String reason = fe.isBindingFailure() ? ValidationMessages.PAGE : reason(fe.getDefaultMessage());
        return new FieldErrorItem(fe.getField(), reason);
    }

    private static String reason(String message) {
        return message == null ? ErrorCode.VALIDATION_FAILED.getMessage() : message;
    }

    private static String lastNode(Path path) {
        String last = null;
        for (Path.Node node : path) {
            last = node.getName();
        }
        return last;
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatus status, ErrorResponse body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    private static ResponseEntity<Object> respondObject(HttpStatus status, ErrorResponse body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
