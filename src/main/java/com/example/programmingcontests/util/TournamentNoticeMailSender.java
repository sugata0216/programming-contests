package com.example.programmingcontests.util;

import com.example.programmingcontests.entity.Tournament;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

// 大会を公開したことを、利用者に1人1通のメールで知らせる。メールの URL はメール認証を兼ねる
@Component
public class TournamentNoticeMailSender {
    private static final Logger log = LoggerFactory.getLogger(TournamentNoticeMailSender.class);
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy年M月d日(E) HH:mm", Locale.JAPANESE);

    private final JavaMailSender mailSender;
    private final TaskExecutor taskExecutor;
    private final String fromAddress;
    private final String baseUrl;

    public TournamentNoticeMailSender(JavaMailSender mailSender,
                                      @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor,
                                      @Value("${app.mail.from}") String fromAddress,
                                      @Value("${app.base-url}") String baseUrl) {
        this.mailSender = mailSender;
        this.taskExecutor = taskExecutor;
        this.fromAddress = fromAddress;
        this.baseUrl = baseUrl;
    }

    // トランザクションがコミットされた後に、別のスレッドで送る。ロールバックされたら送らない。
    // 送った分は取り消せないので、送れなくても公開は取り消さず、件数をログに残す。トランザクションの中で呼ぶこと
    public void sendAfterCommit(Tournament tournament, Map<String, String> tokensByMail) {
        if (tokensByMail.isEmpty()) {
            return;
        }
        SimpleMailMessage[] messages = tokensByMail.entrySet().stream()
                .map(entry -> toMessage(tournament, entry.getKey(), entry.getValue()))
                .toArray(SimpleMailMessage[]::new);
        int tournamentId = tournament.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    taskExecutor.execute(() -> send(tournamentId, messages));
                } catch (RuntimeException e) {
                    // 公開は済んでいるので、送信用のスレッドが受け付けなくても画面はエラーにしない
                    logFailure(tournamentId, messages.length, messages.length, e);
                }
            }
        });
    }

    // まとめて渡すと、1回の接続で順に送り、送れないものがあっても残りを続けてから例外を投げる
    private void send(int tournamentId, SimpleMailMessage[] messages) {
        try {
            mailSender.send(messages);
        } catch (MailSendException e) {
            logFailure(tournamentId, e.getFailedMessages().size(), messages.length, e);
        } catch (RuntimeException e) {
            // SMTP サーバーにログインできないときなど。1通も送れていない
            logFailure(tournamentId, messages.length, messages.length, e);
        }
    }

    // 例外のメッセージには宛先が入ることがあるので、クラス名だけを出す
    private void logFailure(int tournamentId, int failed, int total, RuntimeException e) {
        log.warn("大会の通知メールを送れませんでした: 大会 {}、{} 通のうち {} 通、{}",
                tournamentId, total, failed, e.getClass().getName());
    }

    private SimpleMailMessage toMessage(Tournament tournament, String to, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject("FABuilder 大会のお知らせ");
        message.setText("大会が公開されました。\n\n"
                + "大会名: " + tournament.getName() + "\n"
                + "開催日時: " + tournament.getDate().atZoneSameInstant(JST).format(DATE_FORMAT) + "\n"
                + "制限時間: " + tournament.getTimeLimit() + "分\n\n"
                + "概要:\n" + tournament.getDescription() + "\n\n"
                + "次の URL を開くと、メール認証が完了し、ログインすると大会の詳細へ進みます。\n"
                + "大会が始まるまで使えます。\n\n"
                + baseUrl + "/email-verification?token=" + token + "\n\n"
                + "この URL はあなた専用です。ほかの人に教えないでください。\n");
        return message;
    }
}
