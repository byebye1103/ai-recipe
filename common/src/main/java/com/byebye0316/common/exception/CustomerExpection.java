package com.byebye0316.common.exception;

import com.byebye0316.common.enums.ErrorCode;
import lombok.Getter;

@Getter
public class CustomerExpection
        extends RuntimeException {
    private final ErrorCode error;

    public CustomerExpection(ErrorCode error) {
        super(error.getMessage());
        this.error = error;

    }

    public CustomerExpection(
            ErrorCode error,
            String message) {
        super(message);
        this.error = error;
    }
}
