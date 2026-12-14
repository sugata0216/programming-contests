package com.example.programmingcontests.util;

// Judge0 の結果1件。stdout・compileOutput・stderr は base64 を戻した値で、ないときは null。
// statusId は Judge0 の status.id で、Judge0 にないトークンは 0
public record Judge0Result(String token, int statusId, String time, String stdout, String compileOutput, String stderr) {
}
