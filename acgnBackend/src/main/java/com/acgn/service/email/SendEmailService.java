package com.acgn.service.email;

/**
 * 邮件发送服务接口
 * 定义邮件发送相关的方法
 */
public interface SendEmailService {

    /**
     * 发送简单文本邮件
     *
     * @param to 收件人邮箱
     * @param subject 邮件标题
     * @param text 邮件内容
     */
    void sendSimpleEmail(String to, String subject, String text);
}
