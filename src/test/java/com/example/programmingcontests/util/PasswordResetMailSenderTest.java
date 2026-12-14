package com.example.programmingcontests.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PasswordResetMailSenderTest {
    private JavaMailSender mailSender;
    private PasswordResetMailSender sender;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        // その場で実行する TaskExecutor を渡し、別スレッドを待たずに確かめる
        sender = new PasswordResetMailSender(mailSender, Runnable::run, "from@example.com");
        // トランザクションの中で呼ばれたときと同じように、コミット後の処理を登録できるようにする
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        // 同期の状態はスレッドに残るので、ほかのテストに持ち越さないように片付ける
        TransactionSynchronizationManager.clearSynchronization();
    }

    private TransactionSynchronization registered() {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        assertEquals(1, synchronizations.size());
        return synchronizations.get(0);
    }

    @Test
    void コミットの後にメールを送る() {
        sender.sendAfterCommit("taro@morijyobi.ac.jp", "http://localhost:8080/password/reset/new?token=abc");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        registered().afterCommit();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals("from@example.com", message.getFrom());
        assertArrayEquals(new String[]{"taro@morijyobi.ac.jp"}, message.getTo());
        assertEquals("FABuilder パスワードの再設定", message.getSubject());
        assertEquals("""
                パスワードの再設定を受け付けました。
                次の URL を開いて、新しいパスワードを設定してください。

                http://localhost:8080/password/reset/new?token=abc

                この URL の有効期限は1時間です。
                パスワードの再設定を申請していない場合は、このメールを無視してください。
                """, message.getText());
    }

    @Test
    void ロールバックしたらメールを送らない() {
        sender.sendAfterCommit("taro@morijyobi.ac.jp", "http://localhost:8080/password/reset/new?token=abc");

        registered().afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void 送信に失敗しても例外を外へ伝えない() {
        doThrow(new MailSendException("taro@morijyobi.ac.jp に送れません")).when(mailSender).send(any(SimpleMailMessage.class));
        sender.sendAfterCommit("taro@morijyobi.ac.jp", "http://localhost:8080/password/reset/new?token=abc");

        assertDoesNotThrow(() -> registered().afterCommit());
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void 送信用のスレッドが受け付けなくても例外を外へ伝えない() {
        PasswordResetMailSender rejecting = new PasswordResetMailSender(mailSender, task -> {
            throw new java.util.concurrent.RejectedExecutionException("満杯");
        }, "from@example.com");
        rejecting.sendAfterCommit("taro@morijyobi.ac.jp", "http://localhost:8080/password/reset/new?token=abc");

        assertDoesNotThrow(() -> registered().afterCommit());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
