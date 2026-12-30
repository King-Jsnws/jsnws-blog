package com.vates.server.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import javax.servlet.http.HttpServletRequest;

/**
 * 全局异常处理：一律 HTTP 200 + 业务码，与前端拦截器的约定保持一致。
 * 业务异常返回可直接展示的提示；未预期异常只记录日志，对外返回通用提示，避免泄露内部细节。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public Result<Void> handleApiException(ApiException e, HttpServletRequest request) {
        log.warn("业务异常：{} {} - {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return Result.error(e.getMessage());
    }

    /** 上传超过 multipart 上限：给出可读提示，避免落到通用异常 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSize(MaxUploadSizeExceededException e, HttpServletRequest request) {
        log.warn("上传文件超过大小限制：{} {}", request.getMethod(), request.getRequestURI());
        return Result.error("文件大小超出限制，单个文件不能超过 200MB！");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        log.error("未处理异常：{} {}", request.getMethod(), request.getRequestURI(), e);
        return Result.error("服务异常，请稍后重试");
    }
}
