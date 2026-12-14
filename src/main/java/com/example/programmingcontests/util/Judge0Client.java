package com.example.programmingcontests.util;

import com.example.programmingcontests.exception.Judge0UnavailableException;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Judge0 の batch API を呼ぶ。送受信は base64 にする（UTF-8 でない出力や制御文字で Judge0 がエラーにしないため）。
 * Judge0 の1回の batch の上限（既定で20件）に合わせ、20件ずつに分けて送り、結果は元の順に並べて返す。
 */
@Component
public class Judge0Client {
    private static final int BATCH_SIZE = 20;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);
    private static final String RESULT_FIELDS = "token,status,time,stdout,compile_output,stderr";

    private final RestClient restClient;

    @Autowired
    public Judge0Client(@Value("${judge0.base-url}") String baseUrl) {
        // Judge0 1.13.1 は chunked 転送の本文を読めない（提出が0件に見える）ので、本文を溜めて Content-Length を付けて送る
        this(RestClient.builder().requestFactory(new BufferingClientHttpRequestFactory(requestFactory())), baseUrl);
    }

    // Judge0 が応答しないまま止まっても、アプリの処理がふさがり続けないように時間を切る
    private static JdkClientHttpRequestFactory requestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }

    // テストでは、MockRestServiceServer をつないだ builder を渡す
    Judge0Client(RestClient.Builder builder, String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /** テストケースを Judge0 に送り、トークンをテストケースの順に返す */
    public List<String> submitBatch(int judge0LanguageId, int memoryLimit, String sourceCode,
                                    List<Judge0Testcase> testcases) {
        List<String> tokens = new ArrayList<>();
        for (List<Judge0Testcase> chunk : chunks(testcases)) {
            List<Map<String, Object>> submissions = new ArrayList<>();
            for (Judge0Testcase testcase : chunk) {
                submissions.add(Map.of(
                        "language_id", judge0LanguageId,
                        "source_code", encode(sourceCode),
                        "stdin", encode(testcase.stdin()),
                        "expected_output", encode(testcase.expectedOutput()),
                        "memory_limit", memoryLimit));
            }
            TokenResponse[] response = call(() -> restClient.post()
                    .uri("/submissions/batch?base64_encoded=true")
                    .body(Map.of("submissions", submissions))
                    .retrieve()
                    .body(TokenResponse[].class));
            for (TokenResponse token : response) {
                tokens.add(token.token());
            }
        }
        return tokens;
    }

    /** トークンの結果を、トークンの順に返す。Judge0 にないトークンは statusId 0 で返す */
    public List<Judge0Result> getBatch(List<String> tokens) {
        List<Judge0Result> results = new ArrayList<>();
        for (List<String> chunk : chunks(tokens)) {
            SubmissionsResponse response = call(() -> restClient.get()
                    // トークンは UUID の形（呼ぶ側で確かめる）なので、そのまま URL に入れる
                    .uri("/submissions/batch?tokens=" + String.join(",", chunk)
                            + "&base64_encoded=true&fields=" + RESULT_FIELDS)
                    .retrieve()
                    .body(SubmissionsResponse.class));
            for (int i = 0; i < chunk.size(); i++) {
                Submission submission = response.submissions().get(i);
                if (submission == null) {
                    // Judge0 にないトークンは null で返る。状態 0（どの状態でもない）として返す
                    results.add(new Judge0Result(chunk.get(i), 0, null, null, null, null));
                    continue;
                }
                results.add(new Judge0Result(submission.token(), submission.status().id(), submission.time(),
                        decode(submission.stdout()), decode(submission.compileOutput()), decode(submission.stderr())));
            }
        }
        return results;
    }

    private static <T> List<List<T>> chunks(List<T> list) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            chunks.add(list.subList(i, Math.min(i + BATCH_SIZE, list.size())));
        }
        return chunks;
    }

    private static <T> T call(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException e) {
            throw new Judge0UnavailableException("Judge0 を呼べませんでした", e);
        }
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
    }

    // Judge0 は base64 を60文字ごとに改行して返すことがあるので、改行を許す MIME の形で戻す
    private static String decode(String value) {
        return value == null ? null : new String(Base64.getMimeDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private record TokenResponse(String token) {
    }

    private record SubmissionsResponse(List<Submission> submissions) {
    }

    private record Status(int id) {
    }

    private record Submission(String token, Status status, String time, String stdout,
                              @JsonProperty("compile_output") String compileOutput, String stderr) {
    }
}
