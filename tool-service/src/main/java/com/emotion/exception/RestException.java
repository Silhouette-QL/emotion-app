package com.emotion.exception;

import com.emotion.rest.RestCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;

@EqualsAndHashCode(callSuper = true)
@Data
public class RestException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 6772228254962589738L;

    private int code;


    public RestException(int code, String message) {
        super(message);
        this.code = code;
    }

    public RestException(String message) {
        this(RestCode.SUCCESS.getCode(), message);
    }

    public RestException(RestCode rc) {
        this(rc.getCode(), rc.getMessage());
    }

    @Override
    public String toString() {
        String s = getClass().getName();
        String message = this.getMessage();
        return (message != null) ? (s + ": " + message) : s;
    }
}
