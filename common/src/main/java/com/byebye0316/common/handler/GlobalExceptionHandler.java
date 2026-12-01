package com.byebye0316.common.handler;

import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.common.result.Result;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> maxUploadHandler() {
        ErrorCode code = ErrorCode.PARAM_ERROR;
        return ResponseEntity.status(code.getHttpStatus())
                             .body(new Result<>(code.getCode(), "图片超过上传大小限制", null));
    }

    @ExceptionHandler(CustomerExpection.class)
    public ResponseEntity<Result<Void>> customerHandler(CustomerExpection error) {
        ErrorCode code = error.getError();
        return ResponseEntity.status(code.getHttpStatus())
                             .body(new Result<>(code.getCode(), error.getMessage(), null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> validHandler(MethodArgumentNotValidException error) {
        ErrorCode code = ErrorCode.PARAM_ERROR;
        String message = error.getBindingResult()
                              .getFieldError() == null
                              ? code.getMessage()
                              : error.getBindingResult().getFieldError().getDefaultMessage();
        return ResponseEntity.status(code.getHttpStatus())
                             .body(new Result<>(code.getCode(), message, null));
    }
}
