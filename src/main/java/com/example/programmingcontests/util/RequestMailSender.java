package com.example.programmingcontests.util;

import com.example.programmingcontests.dto.ReviewResultDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.List;

// チェックリクエストに関するメールを送る
@Component
public class RequestMailSender {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String baseUrl;

    public RequestMailSender(JavaMailSender mailSender,
                             @Value("${app.mail.from}") String fromAddress,
                             @Value("${app.base-url}") String baseUrl) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.baseUrl = baseUrl;
    }

    // 問題の作成者に、判断の結果を1通で送る。送信に失敗したら例外をそのまま投げる
    public void sendReviewResult(String to, String requestDescription, List<ReviewResultDto> results) {
        StringBuilder text = new StringBuilder();
        text.append("チェックリクエストの結果をお知らせします。\n\n");
        text.append("リクエストの説明:\n").append(requestDescription).append("\n\n");
        text.append("結果:\n");
        for (ReviewResultDto result : results) {
            if ("approved".equals(result.getQuestionStatus())) {
                text.append("- ").append(result.getQuestionName()).append(": 許可\n");
            } else {
                text.append("- ").append(result.getQuestionName()).append(": 拒否\n");
                text.append("  理由: ").append(result.getReviewReason()).append("\n");
            }
        }
        text.append("\n問題一覧: ").append(baseUrl).append("/admin/questions\n");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject("FABuilder チェックリクエストの結果");
        message.setText(text.toString());
        mailSender.send(message);
    }

    // 大会運営がチェックリクエストを送ったことを、管理者に1人1通で知らせる。送信に失敗したら例外をそのまま投げる
    public void sendRequestNotice(List<String> to, String requesterName, String description, List<String> questionNames) {
        StringBuilder text = new StringBuilder();
        text.append("チェックリクエストが届きました。\n\n");
        text.append("送った人: ").append(requesterName).append("\n\n");
        text.append("リクエストの説明:\n").append(description).append("\n\n");
        text.append("問題:\n");
        for (String questionName : questionNames) {
            text.append("- ").append(questionName).append("\n");
        }
        text.append("\n問題一覧: ").append(baseUrl).append("/admin/questions\n");

        SimpleMailMessage[] messages = to.stream().map(address -> {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(address);
            message.setSubject("FABuilder チェックリクエストが届きました");
            message.setText(text.toString());
            return message;
        }).toArray(SimpleMailMessage[]::new);
        mailSender.send(messages);
    }
}
