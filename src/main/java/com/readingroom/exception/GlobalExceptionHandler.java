package com.readingroom.exception;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.readingroom.dto.ErrorResponse;

import lombok.extern.slf4j.Slf4j;

// 모든 에러 응답을 { "code": ..., "message": ... } 한 가지 형식으로 맞춘다
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 서비스에서 직접 던진 규칙 위반 예외
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        return ResponseEntity.status(e.getStatus())
                .body(new ErrorResponse(e.getCode(), e.getMessage()));
    }

    // @Valid 검증 실패: 첫 번째 오류 메시지만 내려준다
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_INPUT", message));
    }

    // JSON 형식이 틀렸거나 값을 변환하지 못함 (예: 시각에 "25:00", 숫자 자리에 문자)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_INPUT", "입력값 형식이 올바르지 않습니다."));
    }

    // 주소나 쿼리의 값 형식이 틀림 (예: /api/rooms/abc/seats, ?from=2025-1-6), 필요한 쿼리 값이 없음
    @ExceptionHandler({ MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class })
    public ResponseEntity<ErrorResponse> handleBadParameter(Exception e) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_INPUT", "요청 값의 형식이 올바르지 않습니다."));
    }

    // DB UNIQUE 제약 위반. 서비스에서 중복을 먼저 확인하지만, 두 요청이 동시에 확인을 통과하면 DB가 막는다
    // (예: 같은 아이디로 동시에 회원가입, 같은 좌석 번호를 동시에 추가)
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("DUPLICATE", "이미 등록된 값입니다. 확인 후 다시 시도해 주세요."));
    }

    // 위에서 처리하지 못한 나머지 예외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        // 없는 주소(404), 허용하지 않는 메서드(405)처럼 Spring MVC가 던지는 예외는 알맞은 상태 코드를 이미 갖고 있다
        if (e instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            String message = status.value() == 404 ? "요청한 주소를 찾을 수 없습니다." : "처리할 수 없는 요청입니다.";
            return ResponseEntity.status(status)
                    .body(new ErrorResponse("REQUEST_ERROR", message));
        }

        // 예상하지 못한 오류: 원인을 찾을 수 있게 로그를 남기고, 사용자에게는 내부 정보를 보여 주지 않는다
        log.error("처리하지 못한 예외", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR", "서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."));
    }
}
