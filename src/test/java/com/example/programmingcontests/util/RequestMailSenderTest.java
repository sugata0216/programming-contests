package com.example.programmingcontests.util;

import com.example.programmingcontests.dto.ReviewResultDto;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RequestMailSenderTest {

    private static ReviewResultDto result(String name, String status, String reason) {
        ReviewResultDto dto = new ReviewResultDto();
        dto.setQuestionName(name);
        dto.setQuestionStatus(status);
        dto.setReviewReason(reason);
        dto.setCreatorMail("owner@example.com");
        return dto;
    }

    @Test
    void 結果のメールを送る() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        RequestMailSender sender = new RequestMailSender(mailSender, "from@example.com", "http://localhost:8080");

        sender.sendReviewResult("owner@example.com", "確認お願いします",
                List.of(result("問題A", "approved", null), result("問題B", "not_approved", "直してください")));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals("from@example.com", message.getFrom());
        assertArrayEquals(new String[]{"owner@example.com"}, message.getTo());
        assertEquals("FABuilder チェックリクエストの結果", message.getSubject());
        assertEquals("""
                チェックリクエストの結果をお知らせします。

                リクエストの説明:
                確認お願いします

                結果:
                - 問題A: 許可
                - 問題B: 拒否
                  理由: 直してください

                問題一覧: http://localhost:8080/admin/questions
                """, message.getText());
    }
}
