package com.yupi.springbootinit.service.impl;

import com.yupi.springbootinit.service.EmailService;
import jakarta.annotation.Resource;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * 邮件服务实现
 */
@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    @Resource
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Override
    public boolean sendVerificationCode(String toEmail, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("【知食煮意】邮箱验证码");

            // HTML邮件内容
            String htmlContent = buildVerificationEmailHtml(code);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("验证码邮件发送成功，收件人: {}", toEmail);
            return true;
        } catch (MessagingException e) {
            log.error("验证码邮件发送失败(MessagingException)，收件人: {}, 错误信息: {}", toEmail, e.getMessage(), e);
            return false;
        } catch (Exception e) {
            log.error("发送邮件时发生未知错误，收件人: {}, 错误类型: {}, 错误信息: {}", toEmail, e.getClass().getName(), e.getMessage(), e);
            return false;
        }
    }

    @Override
    public boolean sendSimpleEmail(String toEmail, String subject, String content) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(content);

            mailSender.send(message);
            log.info("简单邮件发送成功，收件人: {}", toEmail);
            return true;
        } catch (Exception e) {
            log.error("简单邮件发送失败，收件人: {}, 错误: {}", toEmail, e.getMessage());
            return false;
        }
    }

    /**
     * 构建验证码邮件的HTML内容
     */
    private String buildVerificationEmailHtml(String code) {
        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <style>
                        body { font-family: 'Microsoft YaHei', Arial, sans-serif; background-color: #f5f5f5; margin: 0; padding: 20px; }
                        .container { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 12px rgba(0,0,0,0.1); }
                        .header { background: linear-gradient(135deg, #ff7a00 0%, #ff9d3d 100%); color: white; padding: 30px; text-align: center; }
                        .header h1 { margin: 0; font-size: 28px; font-weight: 600; }
                        .content { padding: 40px 30px; }
                        .greeting { font-size: 16px; color: #333; margin-bottom: 20px; line-height: 1.6; }
                        .code-box { background: linear-gradient(135deg, #fff8f0 0%, #ffe4d6 100%); border-left: 4px solid #ff7a00; padding: 20px; margin: 30px 0; text-align: center; border-radius: 8px; }
                        .code-label { font-size: 14px; color: #666; margin-bottom: 10px; }
                        .code { font-size: 36px; font-weight: bold; color: #ff7a00; letter-spacing: 8px; font-family: 'Courier New', monospace; }
                        .notice { background-color: #fff5ec; border-left: 4px solid #ff9d3d; padding: 15px; margin: 20px 0; border-radius: 4px; }
                        .notice p { margin: 5px 0; font-size: 14px; color: #666; line-height: 1.6; }
                        .footer { background-color: #f8f9fa; padding: 20px; text-align: center; font-size: 12px; color: #999; }
                        .footer a { color: #ff7a00; text-decoration: none; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h1>🍳 知食煮意</h1>
                        </div>
                        <div class="content">
                            <div class="greeting">
                                <p>您好！</p>
                                <p>感谢您注册知食煮意平台。请使用以下验证码完成注册：</p>
                            </div>
                            
                            <div class="code-box">
                                <div class="code-label">您的验证码</div>
                                <div class="code">""" + code + """
                </div>
                            </div>
                            
                            <div class="notice">
                                <p><strong>⏰ 重要提示：</strong></p>
                                <p>• 验证码有效期为 <strong>10分钟</strong>，请尽快使用</p>
                                <p>• 如果这不是您本人的操作，请忽略此邮件</p>
                                <p>• 为了您的账号安全，请勿将验证码透露给他人</p>
                            </div>
                            
                            <div class="greeting">
                                <p>祝您使用愉快！</p>
                                <p style="margin-top: 20px; color: #999; font-size: 14px;">此邮件由系统自动发送，请勿直接回复。</p>
                            </div>
                        </div>
                        <div class="footer">
                            <p>© 2025 知食煮意 Chef's Way | 让烹饪更简单</p>
                            <p>如有问题，请联系 <a href="mailto:support@chefsway.com">support@chefsway.com</a></p>
                        </div>
                    </div>
                </body>
                </html>
                """;
    }
}
