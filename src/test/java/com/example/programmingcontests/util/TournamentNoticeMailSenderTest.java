package com.example.programmingcontests.util;

import com.example.programmingcontests.entity.Tournament;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class TournamentNoticeMailSenderTest {
    private JavaMailSender mailSender;
    private TournamentNoticeMailSender sender;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        // その場で実行する TaskExecutor を渡し、別スレッドを待たずに確かめる
        sender = new TournamentNoticeMailSender(mailSender, Runnable::run, "from@example.com", "http://localhost:8080");
        // トランザクションの中で呼ばれたときと同じように、コミット後の処理を登録できるようにする
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        // 同期の状態はスレッドに残るので、ほかのテストに持ち越さないように片付ける
        TransactionSynchronizationManager.clearSynchronization();
    }

    private Tournament tournament() {
        Tournament tournament = new Tournament();
        tournament.setId(10);
        tournament.setName("春の大会");
        // 日本時間では 2099/04/01 10:00
        tournament.setDate(OffsetDateTime.parse("2099-04-01T01:00:00Z"));
        tournament.setTimeLimit(120);
        tournament.setDescription("初心者向けです");
        return tournament;
    }

    private Map<String, String> twoUsers() {
        Map<String, String> tokens = new LinkedHashMap<>();
        tokens.put("a@morijyobi.ac.jp", "token-a");
        tokens.put("b@morijyobi.ac.jp", "token-b");
        return tokens;
    }

    private TransactionSynchronization registered() {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        assertEquals(1, synchronizations.size());
        return synchronizations.get(0);
    }

    @Test
    void コミットの後に1人1通ずつ自分のURLを送る() {
        sender.sendAfterCommit(tournament(), twoUsers());
        verifyNoInteractions(mailSender);

        registered().afterCommit();

        ArgumentCaptor<SimpleMailMessage[]> captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage[] messages = captor.getValue();
        assertEquals(2, messages.length);
        assertEquals("from@example.com", messages[0].getFrom());
        assertArrayEquals(new String[]{"a@morijyobi.ac.jp"}, messages[0].getTo());
        assertEquals("FABuilder 大会のお知らせ", messages[0].getSubject());
        assertEquals("""
                大会が公開されました。

                大会名: 春の大会
                開催日時: 2099年4月1日(水) 10:00
                制限時間: 120分

                概要:
                初心者向けです

                次の URL を開くと、メール認証が完了し、ログインすると大会の詳細へ進みます。
                大会が始まるまで使えます。

                http://localhost:8080/email-verification?token=token-a

                この URL はあなた専用です。ほかの人に教えないでください。
                """, messages[0].getText());
        assertArrayEquals(new String[]{"b@morijyobi.ac.jp"}, messages[1].getTo());
        assertTrue(messages[1].getText().contains("token=token-b\n"));
        assertFalse(messages[1].getText().contains("token-a"));
    }

    @Test
    void ロールバックしたら送らない() {
        sender.sendAfterCommit(tournament(), twoUsers());

        registered().afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verifyNoInteractions(mailSender);
    }

    @Test
    void 宛先がなければ何もしない() {
        sender.sendAfterCommit(tournament(), Map.of());

        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
    }

    @Test
    void 一部を送れなくても例外を外へ伝えず送れなかった数をログに残す(CapturedOutput output) {
        SimpleMailMessage failed = new SimpleMailMessage();
        failed.setTo("a@morijyobi.ac.jp");
        doThrow(new MailSendException(Map.of(failed, new RuntimeException("a@morijyobi.ac.jp に送れません"))))
                .when(mailSender).send(any(SimpleMailMessage[].class));
        sender.sendAfterCommit(tournament(), twoUsers());

        assertDoesNotThrow(() -> registered().afterCommit());

        assertTrue(output.getOut().contains("大会 10、2 通のうち 1 通"), output.getOut());
        // 宛先やトークンはログに出さない
        assertFalse(output.getOut().contains("a@morijyobi.ac.jp"));
        assertFalse(output.getOut().contains("token-a"));
    }

    @Test
    void メールサーバーにログインできなければ全部を送れなかった数にする(CapturedOutput output) {
        doThrow(new MailAuthenticationException("x")).when(mailSender).send(any(SimpleMailMessage[].class));
        sender.sendAfterCommit(tournament(), twoUsers());

        assertDoesNotThrow(() -> registered().afterCommit());

        assertTrue(output.getOut().contains("大会 10、2 通のうち 2 通"), output.getOut());
    }

    @Test
    void 送信用のスレッドが受け付けなくても例外を外へ伝えない() {
        TournamentNoticeMailSender rejecting = new TournamentNoticeMailSender(mailSender, task -> {
            throw new RejectedExecutionException("満杯");
        }, "from@example.com", "http://localhost:8080");
        rejecting.sendAfterCommit(tournament(), twoUsers());

        assertDoesNotThrow(() -> registered().afterCommit());
        verifyNoInteractions(mailSender);
    }
}
