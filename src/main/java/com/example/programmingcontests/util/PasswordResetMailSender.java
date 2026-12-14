package com.example.programmingcontests.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// パスワード再設定のメールを送る。
// 登録済みのアドレスのときだけ応答が遅くならないように、送信は待たずに別のスレッドで行う
@Component
public class PasswordResetMailSender {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailSender.class);

    private final JavaMailSender mailSender;
    private final TaskExecutor taskExecutor;
    private final String fromAddress;

    public PasswordResetMailSender(JavaMailSender mailSender,
                                   @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor,
                                   @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.taskExecutor = taskExecutor;
        this.fromAddress = fromAddress;
    }

    // トランザクションがコミットされた後に、別のスレッドでメールを送る。ロールバックされたら送らない。
    // トランザクションの中で呼ぶこと。外で呼ぶと registerSynchronization が IllegalStateException を投げる（捕まえずにそのまま投げる）
    public void sendAfterCommit(String to, String resetUrl) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    taskExecutor.execute(() -> send(to, resetUrl));
                } catch (RuntimeException e) {
                    // 送信用のスレッドが受け付けなくても、登録済みのアドレスのときだけ応答が変わらないようにする
                    log.warn("パスワード再設定のメールを送れませんでした: {}", e.getClass().getName());
                }
            }
        });
    }

    private void send(String to, String resetUrl) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject("FABuilder パスワードの再設定");
        message.setText("パスワードの再設定を受け付けました。\n"
                + "次の URL を開いて、新しいパスワードを設定してください。\n\n"
                + resetUrl + "\n\n"
                + "この URL の有効期限は1時間です。\n"
                + "パスワードの再設定を申請していない場合は、このメールを無視してください。\n");
        try {
            mailSender.send(message);
        } catch (RuntimeException e) {
            // 例外のメッセージには SMTP サーバーの応答（宛先を含むことがある）が入るので、クラス名だけを出す
            log.warn("パスワード再設定のメールを送れませんでした: {}", e.getClass().getName());
        }
    }
}
