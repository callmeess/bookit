package com.bookit.Api.services.dto;

import java.util.Optional;
import java.util.function.Function;

public class ServiceResult<T> {
    private final T data;
    private final String errorMessage;
    private final ResultStatus status;
    private final long timestamp;

    public enum ResultStatus {
        SUCCESS,
        NOT_FOUND,
        VALIDATION_ERROR,
        CONFLICT,
        UNAUTHORIZED,
        FORBIDDEN,
        ERROR
    }

    private ServiceResult(T data, String errorMessage, ResultStatus status) {
        this.data = data;
        this.errorMessage = errorMessage;
        this.status = status;
        this.timestamp = System.currentTimeMillis();
    }

    public static <T> ServiceResult<T> success(T data) {
        return new ServiceResult<>(data, null, ResultStatus.SUCCESS);
    }

    public static <T> ServiceResult<T> notFound(String message) {
        return new ServiceResult<>(null, message, ResultStatus.NOT_FOUND);
    }

    public static <T> ServiceResult<T> validationError(String message) {
        return new ServiceResult<>(null, message, ResultStatus.VALIDATION_ERROR);
    }

    public static <T> ServiceResult<T> conflict(String message) {
        return new ServiceResult<>(null, message, ResultStatus.CONFLICT);
    }

    public static <T> ServiceResult<T> unauthorized(String message) {
        return new ServiceResult<>(null, message, ResultStatus.UNAUTHORIZED);
    }

    public static <T> ServiceResult<T> forbidden(String message) {
        return new ServiceResult<>(null, message, ResultStatus.FORBIDDEN);
    }

    public static <T> ServiceResult<T> error(String message) {
        return new ServiceResult<>(null, message, ResultStatus.ERROR);
    }

    public boolean isSuccess() {
        return status == ResultStatus.SUCCESS;
    }

    public boolean isError() {
        return !isSuccess();
    }

    public ResultStatus getStatus() {
        return status;
    }

    public Optional<T> getData() {
        return Optional.ofNullable(data);
    }

    public T getDataOrThrow() {
        if (isSuccess()) {
            return data;
        }
        throw new IllegalStateException("Cannot get data from failed result: " + errorMessage);
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public <R> ServiceResult<R> map(Function<T, R> mapper) {
        if (isSuccess()) {
            return ServiceResult.success(mapper.apply(data));
        }
        return new ServiceResult<>(null, errorMessage, status);
    }

    public T orElse(T defaultValue) {
        return isSuccess() ? data : defaultValue;
    }

    public T orElseGet(Function<String, T> supplier) {
        return isSuccess() ? data : supplier.apply(errorMessage);
    }

}
