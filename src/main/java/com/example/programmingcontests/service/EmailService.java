package com.example.programmingcontests.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/** SMTPを使ったアプリケーションメールの送信処理。 */
@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /** 送信は別スレッドで行う。呼び出し元は待たない。失敗はログに残す */
    @Async
    public void sendVerificationMail(String recipient, String verificationUrl) {
        send(recipient, "FABuilder メールアドレスの確認",
                "次のURLを開いて登録を完了してください:\n" + verificationUrl);
    }

    @Async
    public void sendEntryVerificationMail(String recipient, String verificationUrl) {
        send(recipient, "FABuilder メール認証のお願い",
                "大会へのエントリーには、メールアドレスの確認が必要です。\n"
                        + "次のURLを開いて認証を完了してください:\n" + verificationUrl + "\n\n"
                        + "URLの有効期限が切れたときは、もう一度認証メールを送信してください。\n"
                        + "心当たりがない場合は、このメールを破棄してください。");
    }

    private void send(String recipient, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
        } catch (MailException e) {
            log.error("メールを送信できませんでした: 宛先={}", recipient, e);
        }
    }
}