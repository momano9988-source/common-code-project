package com.ccm.common.error;

import com.ccm.common.api.ErrorResponse;
import com.ccm.common.api.ErrorResponse.FieldErrorItem;
import com.ccm.common.logging.TraceIds;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.List;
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
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.beans.TypeMismatchException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;

/**
 * 전역 예외 처리 (ARCHITECTURE 7절). 모든 오류를 API_SPEC 1.4의 {@link ErrorResponse}로 변환한다.
 * 응답에는 스택·SQL·클래스명을 포함하지 않는다.
 *
 * <p>404(없는 경로)·405·415·406처럼 API_SPEC 2절에 오류 코드가 없는 프레임워크 표준 오류는
 * Spring 기본 처리(상태 코드 유지)에 맡긴다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        log.debug("업무 오류 code={}", code);
        return respond(code.getStatus(), ErrorResponse.of(code, e.getDetails()));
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
        return validationFailed(toFieldErrors(ex.getBindingResult()));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldErrorItem> items = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors errors) {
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
