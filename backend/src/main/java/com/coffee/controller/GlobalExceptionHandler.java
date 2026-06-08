package com.coffee.controller;

import com.coffee.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.io.UnsupportedEncodingException;
import java.nio.charset.CharacterCodingException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleRuntimeException(RuntimeException e) {
        log.error("运行时异常: {}", e.getMessage(), e);

        String message = e.getMessage();
        if (message == null || message.isEmpty()) {
            message = "操作失败，请稍后重试";
        }

        if (isEncodingException(e)) {
            message = "字符编码处理失败，请检查输入内容";
            log.warn("检测到字符编码相关异常", e);
        }

        return ApiResponse.error(message);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleValidationException(Exception e) {
        FieldError fieldError = null;
        if (e instanceof MethodArgumentNotValidException) {
            fieldError = ((MethodArgumentNotValidException) e).getBindingResult().getFieldError();
        } else if (e instanceof BindException) {
            fieldError = ((BindException) e).getBindingResult().getFieldError();
        }
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数校验失败";
        log.warn("参数校验失败: {}", message);
        return ApiResponse.error(400, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleHttpMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMessage());
        return ApiResponse.error(400, "请求格式不正确，请检查输入");
    }

    @ExceptionHandler({CharacterCodingException.class, UnsupportedEncodingException.class})
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleEncodingException(Exception e) {
        log.error("字符编码异常: {}", e.getMessage(), e);
        return ApiResponse.error(400, "字符编码处理失败，请使用常规文字");
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleDataAccessException(DataAccessException e) {
        log.error("数据库访问异常: {}", e.getMessage(), e);

        String message = "数据操作失败";
        String msg = e.getMessage();
        if (msg != null) {
            if (msg.toLowerCase().contains("too long") || msg.contains("too long")) {
                message = "输入内容过长，请精简后重试";
            } else if (msg.toLowerCase().contains("character") || msg.contains("encoding")) {
                message = "输入包含特殊字符，无法保存";
            }
        }

        return ApiResponse.error(500, message);
    }

    @ExceptionHandler(HttpMediaTypeException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleMediaTypeException(HttpMediaTypeException e) {
        log.warn("媒体类型异常: {}", e.getMessage());
        return ApiResponse.error(400, "不支持的请求格式");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleException(Exception e) {
        log.error("系统异常: {}", e.getMessage(), e);

        String message = "系统内部错误";
        if (isEncodingException(e)) {
            message = "字符编码处理失败，请检查输入内容";
        }

        return ApiResponse.error(500, message);
    }

    private boolean isEncodingException(Throwable e) {
        if (e == null) {
            return false;
        }

        String className = e.getClass().getName();
        String message = e.getMessage();

        if (className.contains("CharacterCoding")
                || className.contains("Encoding")
                || className.contains("Charset")
                || className.contains("UnsupportedEncoding")) {
            return true;
        }

        if (message != null) {
            String lowerMsg = message.toLowerCase();
            return lowerMsg.contains("character") && lowerMsg.contains("encode")
                    || lowerMsg.contains("charset")
                    || lowerMsg.contains("utf")
                    || lowerMsg.contains("encoding");
        }

        if (e.getCause() != null && e.getCause() != e) {
            return isEncodingException(e.getCause());
        }

        return false;
    }
}
