package com.vates.server.dto;

/** 系统配置模块请求 DTO */
public class SysConfigRequests {

    /** 发送测试邮件 */
    public static class SendMail {
        private String to;

        public String getTo() { return to; }
        public void setTo(String to) { this.to = to; }
    }
}
