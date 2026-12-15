package com.example.programmingcontests.viewmodel;

import lombok.Data;

// 試し実行のテストケース1件の結果
@Data
public class TrialRunResultViewModel {
    // QUEUED、RUNNING、ACCEPTED、WRONG_ANSWER、TIME_LIMIT_EXCEEDED、MEMORY_LIMIT_EXCEEDED、COMPILE_ERROR、
    // RUNTIME_ERROR、INTERNAL_ERROR
    private String status;
    // 例: 順番待ち、正解
    private String statusLabel;
    // 結果が出たか（順番待ちと実行中は false）
    private boolean finished;
    // 実行時間（秒）。まだないときは null
    private String time;
    // 実際の出力
    private String stdout;
    // コンパイルエラーならコンパイラの出力、実行時エラーなら標準エラー出力、
    // メモリ超過なら説明と標準エラー出力。ほかは null
    private String message;
}
