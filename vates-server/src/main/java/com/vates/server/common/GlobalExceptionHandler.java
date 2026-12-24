package com.vates.server.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;

/**
 * 全局异常处理：业务异常一律 HTTP 200 + 业务码，与前端拦截器的约定保持一致；
 * 唯一例外是未知路由，返回标准 HTTP 404 + code=404（见 handleNotFound）。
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

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        log.error("未处理异常：{} {}", request.getMethod(), request.getRequestURI(), e);
        return Result.error("服务异常，请稍后重试");
    }
}
