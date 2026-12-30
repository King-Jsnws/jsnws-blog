package com.vates.server.common;

import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Locale;

/**
 * 全局异常处理：业务异常一律 HTTP 200 + 业务码，与前端拦截器的约定保持一致；
 * 唯一例外是未知路由，返回标准 HTTP 404 + code=404（见 handleNotFound）。
 * 业务异常返回可直接展示的提示；未预期异常只记录日志，对外返回通用提示，避免泄露内部细节。
 * 客户端提前断开（curl | head、浏览器取消请求等）单独识别，只记一行 warn，不打 ERROR 堆栈。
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

    /**
     * 未知路由：HTTP 404 + code=404。
     * 依赖 spring.mvc.throw-exception-if-no-handler-found=true（并关闭静态资源兜底映射），
     * 否则未匹配路径会先进鉴权拦截器，被当成未登录返回 code=300。
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<Result<Void>> handleNotFound(NoHandlerFoundException e, HttpServletRequest request) {
        // 扫描器会大量请求不存在的路径，用 debug 记录，避免日志被打满
        log.debug("接口不存在：{} {}", request.getMethod(), request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new Result<>(404, "接口不存在", null));
    }

    /**
     * 连接类 IO 异常：客户端提前断开只记一行 warn（不带堆栈），其余 IO 异常按原逻辑处理。
     * 返回 null 表示不再写响应体（连接已断，写回只会再次失败）。
     */
    @ExceptionHandler(IOException.class)
    public Result<Void> handleIOException(IOException e, HttpServletRequest request) {
        if (isClientAbort(e)) {
            log.warn("客户端提前断开：{} {} - {}", request.getMethod(), request.getRequestURI(), e.getMessage());
            return null;
        }
        log.error("IO 异常：{} {}", request.getMethod(), request.getRequestURI(), e);
        return Result.error("服务异常，请稍后重试");
    }

    /**
     * 判定是否为客户端中断连接：Tomcat 的 ClientAbortException，
     * 或底层 BROKEN PIPE / CONNECTION RESET 一类 IOException（含 cause 链）。
     * 真正的读写 IO 错误（磁盘、上传流等）不在此列，仍按 ERROR 处理。
     */
    private boolean isClientAbort(Throwable e) {
        Throwable current = e;
        while (current != null) {
            if (current instanceof ClientAbortException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null) {
                String lower = message.toLowerCase(Locale.ROOT);
                if (lower.contains("broken pipe")
                        || lower.contains("connection reset")
                        || lower.contains("connection was aborted")
                        || lower.contains("connection abort")) {
                    return true;
                }
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return false;
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        log.error("未处理异常：{} {}", request.getMethod(), request.getRequestURI(), e);
        return Result.error("服务异常，请稍后重试");
    }
}
