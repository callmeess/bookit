package com.bookit.Api.adapters.mapper;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.bookit.Api.services.dto.ErrorResponse;
import com.bookit.Api.services.dto.ServiceResult;

public abstract class ResponseMapper<T, R> {

    public ResponseEntity<?> toResponseEntity(ServiceResult<T> result, HttpStatus successStatus) {
        if (result.isSuccess()) {
            T data = result.getData().orElse(null);
            if (data == null) {
                return ResponseEntity.status(successStatus).build();
            }
            R mappedData = mapToDto(data);
            return ResponseEntity.status(successStatus).body(mappedData);
        }

        HttpStatus httpStatus = mapToHttpStatus(result.getStatus());
        ErrorResponse errorResponse = new ErrorResponse(httpStatus, result.getErrorMessage());
        return ResponseEntity.status(httpStatus).body(errorResponse);
    }

    protected abstract R mapToDto(T entity);

    public static <T> ResponseEntity<?> toResponseEntity(ServiceResult<T> result) {
        if (result.isSuccess()) {
            T data = result.getData().orElse(null);

            if (data == null) {
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.ok(data);
        }

        HttpStatus httpStatus = mapToHttpStatus(result.getStatus());
        ErrorResponse errorResponse = new ErrorResponse(httpStatus, result.getErrorMessage());
        return ResponseEntity.status(httpStatus).body(errorResponse);
    }

    public static <T> ResponseEntity<Map<String, T>> toDataResponse(T data) {
        Map<String, T> response = new HashMap<>();
        response.put("data", data);
        return ResponseEntity.ok(response);
    }

    public static <T> ResponseEntity<Map<String, T>> toDataResponse(T data, HttpStatus status) {
        Map<String, T> response = new HashMap<>();
        response.put("data", data);
        return ResponseEntity.status(status).body(response);
    }

    protected static HttpStatus mapToHttpStatus(ServiceResult.ResultStatus status) {
        switch (status) {
            case NOT_FOUND:
                return HttpStatus.NOT_FOUND;
            case VALIDATION_ERROR:
                return HttpStatus.BAD_REQUEST;
            case CONFLICT:
                return HttpStatus.CONFLICT;
            case UNAUTHORIZED:
                return HttpStatus.UNAUTHORIZED;
            case FORBIDDEN:
                return HttpStatus.FORBIDDEN;
            case ERROR:
                return HttpStatus.INTERNAL_SERVER_ERROR;
            default:
                return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}
