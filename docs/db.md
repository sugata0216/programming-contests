# DB 定義

元資料: DB定義.xlsx（外部設計書の「3. DB設計」は別アプリのものなので使いません）。PostgreSQL を想定しています。

## 共通の約束

- 主キーはすべて `id integer GENERATED ALWAYS AS IDENTITY`。
- 日時は `timestamptz`。`created_at` は `current_timestamp` が既定値。`updated_at` は NULL 可。
- 論理削除は `is_deleted boolean`（既定 false）。
- 「NN」は NOT NULL を表します。

## テーブルの関係

- **問題まわり**: `questions` に `sections`、`question_images`、`testcases`、`model_answers` がぶら下がる。難易度は `difficulty`、模範解答の言語は `languages` を参照する。
- **承認リクエスト**: `requests` と `questions` を `request_questions` が多対多でつなぎ、問題ごとの審査結果を持つ。
- **大会まわり**: `tournaments` と `questions` を `question_list` が多対多でつなぐ。`tournaments` と `users` を `entry_users` がつなぐ。
- **提出・採点**: `users_questions`（利用者×大会×問題）は `entry_users` と `question_list` を複合 FK で参照する。テストケースごとの結果は `submission_results`（`users_questions` × `testcases`）に入る。
- **順位**: `rankings`（大会×利用者）。
- **テンプレート**: `templates` と `template_sections`。問題とは FK でつながっていない。

## ユーザー

### users（利用者）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| mail | varchar(255) | NN, UNIQUE | ログイン ID |
| name | varchar(20) | NN | ユーザー名 |
| password | varchar(60) | NN | bcrypt のハッシュ（60文字） |
| is_admin | boolean | NN, 既定 false | 管理者フラグ |
| is_organizer | boolean | NN, 既定 false | 大会運営者フラグ |
| is_active | boolean | NN, 既定 true | false の利用者は、大会へのエントリー時にメール認証が必要になる。ログインの可否には関係しない |
| authenticated_at | timestamptz | 既定 null | 最後にメール認証した日時 |
| created_at | timestamptz | NN | 登録日時 |

### reset_tokens（パスワードリセットトークン）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| token | varchar(255) | NN, UNIQUE | |
| expired_date | timestamptz | NN | 有効期限（発行から1時間） |
| user_id | integer | NN | → users.id |
| created_at | timestamptz | NN | |

## 問題

### questions（問題）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| name | varchar(255) | NN, UNIQUE | 問題名 |
| management_name | varchar(255) | 既定 null | 管理用の名称（例: 2027年夏作成）。運営側だけに表示する |
| difficulty | integer | NN | → difficulty.id |
| notes | text | 既定 null | 備考 |
| statement | text | NN | 問題文。`char_length(statement) < 50000` |
| explanation_input | text | NN | 入力についての説明。`char_length(explanation_input) < 50000` |
| explanation_output | text | NN | 出力についての説明。`char_length(explanation_output) < 50000` |
| is_draft | boolean | NN, 既定 true | 下書きか |
| is_approved | boolean | NN, 既定 false | 承認済みか |
| created_at | timestamptz | NN | |
| created_user_id | integer | NN | → users.id |
| updated_at | timestamptz | | |
| updated_user_id | integer | | → users.id |
| is_deleted | boolean | NN, 既定 false | |

### difficulty（難易度）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| name | varchar(255) | NN | |
| estimated_duration | integer | NN | 目安所要時間 |
| points | integer | NN, 既定 100 | 配点。初級 100、中級 300、上級 600、超級 1000 |

### sections（問題の追加セクション）

問題文は `questions.statement` に入れます。入力と出力の説明は `questions.explanation_input`、`questions.explanation_output` に入れます。これらの必須項目のほかに必要なセクションがあれば、`sections` に入れます。

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| question_id | integer | NN | → questions.id |
| name | text | NN | セクション名 |
| content | text | NN | `char_length(content) < 50000` |
| display_order | integer | NN | UNIQUE(question_id, display_order) |
| created_at | timestamptz | NN | |
| updated_at | timestamptz | | |

### question_images（問題の画像）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| question_id | integer | NN | → questions.id |
| name | uuid | NN, UNIQUE | 画像名 |
| title | varchar(255) | NN | 画像タイトル |
| mimetype | varchar(50) | NN | `image/jpeg`、`image/png`、`image/gif`、`image/webp` のいずれか |
| created_at | timestamptz | NN | |
| created_user_id | integer | NN | → users.id |

### testcases（テストケース）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| question_id | integer | NN | → questions.id（ON DELETE CASCADE） |
| stdin | text | | 標準入力 |
| expected_output | text | NN | 期待出力 |
| is_sample | boolean | NN, 既定 false | 問題文に入力例・出力例として出すか。サンプルも採点に使う |
| display_order | integer | NN | UNIQUE(question_id, display_order) |

### model_answers（模範解答）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| question_id | integer | NN | → questions.id（ON DELETE CASCADE） |
| language_id | integer | NN | → languages.id |
| answer | text | NN | 解答コード |
| created_user_id | integer | NN | → users.id |
| created_at | timestamptz | NN | |
| updated_user_id | integer | | → users.id |
| updated_at | timestamptz | | |

### languages（対応言語）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| name | varchar(255) | NN, UNIQUE | 言語名 |
| version | varchar(255) | | バージョン |
| judge0_language_id | integer | NN, UNIQUE | Judge0 側の言語 ID |

### templates / template_sections（問題文のテンプレート）

問題文のセクション構成をテンプレートとして持ちます。

`templates`:

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| name | varchar(255) | NN | テンプレート名 |
| description | text | NN | `char_length(description) < 50000` |
| difficulty | integer | NN | → difficulty.id |
| display_order | integer | NN, UNIQUE | |
| is_deleted | boolean | NN, 既定 false | |
| created_user_id | integer | NN | → users.id |
| created_at | timestamptz | NN | |
| updated_user_id | integer | | → users.id |
| updated_at | timestamptz | | |

`template_sections`:

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| template_id | integer | NN | → templates.id |
| name | varchar(255) | NN | セクション名 |
| content | text | NN | |
| display_order | integer | NN | UNIQUE(template_id, display_order) |

## 問題の承認リクエスト

### requests（承認リクエスト）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| description | text | NN | 説明 |
| created_at | timestamptz | NN | |
| reviewed_user_id | integer | | → users.id。レビューした管理者 |
| reviewed_at | timestamptz | | 管理者が結果を送信した日時。NULL の間は結果を送信していない（問題の削除で、承認待ちかの判定に使う） |

### request_questions（リクエストに含まれる問題）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| question_id | integer | NN | → questions.id |
| request_id | integer | NN | → requests.id。UNIQUE(question_id, request_id) |
| question_status | varchar(15) | NN, 既定 `not_reviewed` | 承認審査の状態。`not_reviewed`（未審査）/ `approved`（承認）/ `not_approved`（拒否）/ `pending`（保留） |
| review_reason | text | | 拒否理由・修正依頼 |

## 大会

### tournaments（大会）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| name | varchar(255) | NN | 大会名 |
| date | timestamptz | NN | 開始日時 |
| description | text | NN | 概要 |
| time_limit | integer | NN | 制限時間（分）。`time_limit > 0` |
| stop_remaining_time | integer | | 大会終了の何分前に順位表の更新を止めるか。NULL なら終了まで更新する |
| status | varchar(8) | NN, 既定 `before` | `before` / `ongoing` / `after` |
| url | varchar(36) | NN, UNIQUE | 大会ページの URL。大会関連ページのルーティングと重ならないこと |
| created_at | timestamptz | NN | |
| updated_at | timestamptz | | |
| is_published | boolean | NN, 既定 false | 公開済みか |
| is_deleted | boolean | NN, 既定 false | |

画面上の大会の状態との対応: 下書き＝`is_published = false` かつ `before`、公開済み＝`is_published = true` かつ `before`、開催中＝`ongoing`、終了＝`after`。

### tournament_notice_tokens（大会の通知メールのトークン）

大会を公開したときに送るメールの認証 URL が、どの利用者と大会のものかを持ちます。大会が始まるまで使えます（期限の列は持たず、大会の状態と開始日時で判定します）。

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| user_id | integer | NN | → users.id。宛先の利用者 |
| tournament_id | integer | NN | → tournaments.id。UNIQUE(user_id, tournament_id) |
| token_hash | char(64) | NN, UNIQUE | URL に入れるトークンの SHA-256 |
| created_at | timestamptz | NN | |

### question_list（大会の出題問題）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| tournament_id | integer | NN | → tournaments.id |
| question_id | integer | NN | → questions.id。UNIQUE(tournament_id, question_id) |
| question_order | integer | NN | UNIQUE(tournament_id, question_order) |

### entry_users（エントリーした利用者）

xlsx 上の表題は `entered_users`、シート名は `entry_users` です。他テーブルの FK は `entry_users` を参照しています。

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| user_id | integer | NN | → users.id |
| tournament_id | integer | NN | → tournaments.id。UNIQUE(user_id, tournament_id) |
| created_at | timestamptz | NN | 出場決定日時 |

### users_questions（利用者ごとの問題の閲覧・提出）

1行が「ある大会で、ある利用者が、ある問題を開いてから提出するまで」を表します。提出は1問につき1回です。

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| user_id | integer | NN | → users.id。FK(user_id, tournament_id) → entry_users |
| question_id | integer | NN | → questions.id。FK(tournament_id, question_id) → question_list |
| tournament_id | integer | NN | → tournaments.id。UNIQUE(user_id, question_id, tournament_id) |
| answer | text | | 提出したコード |
| language_id | integer | | → languages.id |
| score | numeric(8,1) | | 得点。提出した解答の採点が全部済むと入り、そのあとは変えない。NULL は、まだ計算していない |
| opened_at | timestamptz | NN, 既定 current_timestamp | 問題を開いた日時 |
| submitted_at | timestamptz | | 提出日時 |

### submission_results（テストケースごとの採点結果）

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| users_question_id | integer | NN | → users_questions.id（ON DELETE CASCADE） |
| testcase_id | integer | NN | → testcases.id。UNIQUE(users_question_id, testcase_id) |
| judge0_token | varchar(36) | UNIQUE | Judge0 の実行識別子 |
| status_id | integer | | Judge0 のステータス。`status_id between 1 and 14` |
| stdout | text | | |
| stderr | text | | |
| compile_output | text | | |
| created_at | timestamptz | NN | |
| judged_at | timestamptz | | 判定完了日時 |

### rankings（大会ごとの順位）

アプリが10秒おきに、エントリーした全員の行を計算し直します（`RankingMapper#updateRankings`）。値が変わらない行は書き換えません。

- 計算し直すのは、更新停止の時刻（`tournaments.date` + `time_limit` − `stop_remaining_time` 分）より前の開催中の大会と、終了した大会です。更新停止の時刻を過ぎると、大会が終わるまで変わりません。
- 大会が終わると計算を再開し、採点が全部済んだ時点の値が最終結果になります。`is_published` が true の行が1つでもある大会は、計算し直しません。
- 大会運営が結果を公開すると、その大会の全行の `is_published` を true にします（`RankingService#publishResult`）。
- 順位は保存せず、表示するときに得点の高い順に付けます。同点は同じ順位にし、次の順位は飛ばします。
- 更新停止の時点の順位表は、別に保存しません。その時刻までに全テストケースの判定（`submission_results.judged_at`）が済んだ解答だけを集計して出します（`RankingMapper#selectFrozenRankings`）。大会が終わって `rankings` が最終結果に変わっても、スコアボードには、結果を公開するまでこの順位表を出します。

| カラム | 型 | 制約・既定値 | 備考 |
| --- | --- | --- | --- |
| id | integer | PK | |
| tournament_id | integer | NN | → tournaments.id |
| user_id | integer | NN | → users.id。UNIQUE(tournament_id, user_id) |
| score | numeric(8,1) | NN | 得点 |
| number_of_questions | integer | NN | 全テストケースを通した問題の数 |
| is_published | boolean | NN, 既定 false | 最終結果を公開済みか。同じ大会の行はすべて同じ値にする |
| created_at | timestamptz | NN | |
| updated_at | timestamptz | | |
