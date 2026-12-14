package com.example.programmingcontests.util;

import com.example.programmingcontests.exception.Judge0UnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class Judge0ClientTest {
    private static final String BASE_URL = "http://judge0.test";

    private MockRestServiceServer server;
    private Judge0Client client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new Judge0Client(builder, BASE_URL);
    }

    private static String base64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    // テストケースを n 件作る。入力は "0", "1", ...
    private static List<Judge0Testcase> testcases(int n) {
        return IntStream.range(0, n).mapToObj(i -> new Judge0Testcase(String.valueOf(i), "x")).toList();
    }

    // トークン from から to-1 までを返す、batch の POST の応答
    private static String tokensResponse(int from, int to) {
        return IntStream.range(from, to).mapToObj(i -> "{\"token\":\"t" + i + "\"}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    @Test
    void 送るJSONはbase64で期待出力とメモリの上限を含む() {
        server.expect(requestTo(BASE_URL + "/submissions/batch?base64_encoded=true"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.submissions[0].language_id").value(62))
                .andExpect(jsonPath("$.submissions[0].source_code").value(base64("class Main {}")))
                .andExpect(jsonPath("$.submissions[0].stdin").value(base64("3 4")))
                .andExpect(jsonPath("$.submissions[0].expected_output").value(base64("7")))
                .andExpect(jsonPath("$.submissions[0].memory_limit").value(512000))
                .andRespond(withSuccess("[{\"token\":\"t1\"}]", MediaType.APPLICATION_JSON));

        List<String> tokens = client.submitBatch(62, 512000, "class Main {}", List.of(new Judge0Testcase("3 4", "7")));

        assertEquals(List.of("t1"), tokens);
        server.verify();
    }

    @Test
    void 二十一件は20件と1件に分けて送り順番どおりにトークンを返す() {
        server.expect(requestTo(BASE_URL + "/submissions/batch?base64_encoded=true"))
                .andExpect(jsonPath("$.submissions.length()").value(20))
                .andExpect(jsonPath("$.submissions[0].stdin").value(base64("0")))
                .andRespond(withSuccess(tokensResponse(0, 20), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/submissions/batch?base64_encoded=true"))
                .andExpect(jsonPath("$.submissions.length()").value(1))
                .andExpect(jsonPath("$.submissions[0].stdin").value(base64("20")))
                .andRespond(withSuccess(tokensResponse(20, 21), MediaType.APPLICATION_JSON));

        List<String> tokens = client.submitBatch(71, 128000, "print(1)", testcases(21));

        assertEquals(21, tokens.size());
        assertEquals("t0", tokens.get(0));
        assertEquals("t20", tokens.get(20));
        server.verify();
    }

    @Test
    void 結果のbase64を戻して返す() {
        // Judge0 は base64 を60文字ごとに改行して返すことがあるので、改行入りの値で確かめる
        String longOutput = "こんにちは\n".repeat(10);
        String wrapped = base64(longOutput).replaceAll("(.{60})", "$1\n");
        server.expect(requestTo(BASE_URL
                        + "/submissions/batch?tokens=t1&base64_encoded=true&fields=token,status,time,stdout,compile_output,stderr"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"submissions\":[{\"token\":\"t1\",\"status\":{\"id\":4,\"description\":\"Wrong Answer\"},"
                        + "\"time\":\"0.02\",\"stdout\":\"" + wrapped.replace("\n", "\\n") + "\",\"compile_output\":null,"
                        + "\"stderr\":\"" + base64("エラー") + "\"}]}", MediaType.APPLICATION_JSON));

        List<Judge0Result> results = client.getBatch(List.of("t1"));

        Judge0Result result = results.get(0);
        assertEquals("t1", result.token());
        assertEquals(4, result.statusId());
        assertEquals("0.02", result.time());
        assertEquals(longOutput, result.stdout());
        assertNull(result.compileOutput());
        assertEquals("エラー", result.stderr());
    }

    @Test
    void 結果を取るときは20件ずつ問い合わせて順番どおりに返す() {
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            tokens.add("t" + i);
        }
        String fields = "&base64_encoded=true&fields=token,status,time,stdout,compile_output,stderr";
        server.expect(requestTo(BASE_URL + "/submissions/batch?tokens=" + String.join(",", tokens.subList(0, 20)) + fields))
                .andRespond(withSuccess(submissionsResponse(0, 20), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/submissions/batch?tokens=t20" + fields))
                .andRespond(withSuccess(submissionsResponse(20, 21), MediaType.APPLICATION_JSON));

        List<Judge0Result> results = client.getBatch(tokens);

        assertEquals(21, results.size());
        assertEquals("t0", results.get(0).token());
        assertEquals("t20", results.get(20).token());
        server.verify();
    }

    // 順番待ち（status 1）の結果を、トークン from から to-1 まで返す
    private static String submissionsResponse(int from, int to) {
        return IntStream.range(from, to)
                .mapToObj(i -> "{\"token\":\"t" + i + "\",\"status\":{\"id\":1},\"time\":null,"
                        + "\"stdout\":null,\"compile_output\":null,\"stderr\":null}")
                .collect(Collectors.joining(",", "{\"submissions\":[", "]}"));
    }

    @Test
    void 見つからないトークンは状態0で返す() {
        server.expect(requestTo(BASE_URL
                        + "/submissions/batch?tokens=t1,t2&base64_encoded=true&fields=token,status,time,stdout,compile_output,stderr"))
                .andRespond(withSuccess("{\"submissions\":[null,{\"token\":\"t2\",\"status\":{\"id\":1},\"time\":null,"
                        + "\"stdout\":null,\"compile_output\":null,\"stderr\":null}]}", MediaType.APPLICATION_JSON));

        List<Judge0Result> results = client.getBatch(List.of("t1", "t2"));

        assertEquals(new Judge0Result("t1", 0, null, null, null, null), results.get(0));
        assertEquals(1, results.get(1).statusId());
    }

    @Test
    void Judge0がエラーを返したらJudge0UnavailableException() {
        server.expect(requestTo(BASE_URL + "/submissions/batch?base64_encoded=true"))
                .andRespond(withServerError());

        assertThrows(Judge0UnavailableException.class,
                () -> client.submitBatch(62, 512000, "class Main {}", testcases(1)));
    }
}
