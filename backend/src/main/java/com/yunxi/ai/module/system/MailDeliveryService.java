package com.yunxi.ai.module.system;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.system.dto.MailConfigResponse;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.util.Properties;

@Service
public class MailDeliveryService {

    private final SystemConfigRepository systemConfigRepository;

    public MailDeliveryService(SystemConfigRepository systemConfigRepository) {
        this.systemConfigRepository = systemConfigRepository;
    }

    public void sendHtmlMail(String email, String subject, String text, String html) {
        MailConfigResponse mailConfig = systemConfigRepository.mailConfig();
        String password = systemConfigRepository.mailPassword();
        if (!StringUtils.hasText(mailConfig.getHost())
                || !StringUtils.hasText(mailConfig.getUsername())
                || !StringUtils.hasText(mailConfig.getFromAddress())
                || !StringUtils.hasText(password)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱发送服务未配置");
        }
        JavaMailSender mailSender = buildMailSender(mailConfig, password);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setFrom(mailConfig.getFromAddress(), mailConfig.getSenderName());
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(text, html);
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮件发送失败，请检查邮箱服务配置");
        }
    }

    private JavaMailSender buildMailSender(MailConfigResponse mailConfig, String password) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(mailConfig.getHost());
        sender.setPort(mailConfig.getPort() == null ? 465 : mailConfig.getPort());
        sender.setUsername(mailConfig.getUsername());
        sender.setPassword(password);
        sender.setDefaultEncoding("UTF-8");
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", mailConfig.getSmtpAuth() != null && mailConfig.getSmtpAuth() == 1 ? "true" : "false");
        props.put("mail.smtp.starttls.enable", mailConfig.getStarttlsEnable() != null && mailConfig.getStarttlsEnable() == 1 ? "true" : "false");
        props.put("mail.smtp.ssl.enable", mailConfig.getSslEnable() != null && mailConfig.getSslEnable() == 1 ? "true" : "false");
        return sender;
    }
}
