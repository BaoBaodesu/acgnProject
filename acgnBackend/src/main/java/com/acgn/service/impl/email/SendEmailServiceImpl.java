package com.acgn.service.impl.email;

import com.acgn.service.email.SendEmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * 邮件发送服务实现类
 * 使用 Spring Boot 的 JavaMailSender 来实现邮件发送
 */
@Service
public class SendEmailServiceImpl implements SendEmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Override
    public void sendSimpleEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("1034452732@qq.com"); // 发件人邮箱
        message.setTo(to); // 收件人邮箱
        message.setSubject(subject); // 邮件标题
        message.setText(text); // 邮件内容
        try {
            mailSender.send(message);
            System.out.println("【邮件服务】发送成功 → " + to);
        } catch (MailException e) {
            System.err.println("【邮件服务】发送失败 → " + e.getMessage());
            e.printStackTrace();
        }
    }
}
