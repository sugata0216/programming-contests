-- 起動のたびに schema.sql の後で実行される初期データ
-- どの行も、同じ名前の行がないときだけ入れるので、何度流しても既存の行は変わらない
-- 難易度ごとの推奨時間（分）は仮の値。変えるときは INSERT を直さず、この下に UPDATE を足す

-- 難易度
INSERT INTO difficulty (name, estimated_duration)
SELECT '初級', 15
    WHERE NOT EXISTS (SELECT 1 FROM difficulty WHERE name = '初級');

INSERT INTO difficulty (name, estimated_duration)
SELECT '中級', 30
    WHERE NOT EXISTS (SELECT 1 FROM difficulty WHERE name = '中級');

INSERT INTO difficulty (name, estimated_duration)
SELECT '上級', 60
    WHERE NOT EXISTS (SELECT 1 FROM difficulty WHERE name = '上級');

INSERT INTO difficulty (name, estimated_duration)
SELECT '超級', 90
    WHERE NOT EXISTS (SELECT 1 FROM difficulty WHERE name = '超級');

-- 難易度ごとの配点。初級は列の既定値の 100 のまま
UPDATE difficulty SET points = 300 WHERE name = '中級' AND points <> 300;
UPDATE difficulty SET points = 600 WHERE name = '上級' AND points <> 600;
UPDATE difficulty SET points = 1000 WHERE name = '超級' AND points <> 1000;

-- 対応言語
INSERT INTO languages (name, version, judge0_language_id)
SELECT 'Java', 'OpenJDK 13.0.1', 62
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'Java' OR judge0_language_id = 62);

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'Python', '3.8.1', 71
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'Python' OR judge0_language_id = 71);

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'JavaScript', 'Node.js 12.14.0', 63
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'JavaScript' OR judge0_language_id = 63);

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'PHP', '7.4.1', 68
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'PHP' OR judge0_language_id = 68);

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'C', 'GCC 9.2.0', 50
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'C' OR judge0_language_id = 50);

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'C++', 'GCC 9.2.0', 54
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'C++' OR judge0_language_id = 54);

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'C#', 'Mono 6.6.0.161', 51
    WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'C#' OR judge0_language_id = 51);


-- ============================================================
-- ここから下は開発・動作確認用のサンプルデータ（本番では流さないこと）
        -- 全サンプルアカウントのパスワードは Password123!（bcrypt, cost 10）
-- 固有キー（mail, name, url, token など）が同じ行があれば何もしない
-- 日時は初回投入時の現在時刻が基準
-- ============================================================

-- 利用者
INSERT INTO users (mail, name, password, is_admin, is_organizer, is_active, authenticated_at)
VALUES
    ('admin@morijyobi.ac.jp',     '管理者',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', true,  true,  true,  current_timestamp),
    ('organizer@morijyobi.ac.jp', '大会管理者', '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, true,  true,  current_timestamp),
    ('user1@morijyobi.ac.jp',     'ユーザ1',    '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user2@morijyobi.ac.jp',     'ユーザ2',    '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user3@morijyobi.ac.jp',     'ユーザ3',    '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  NULL),
    ('inactive@morijyobi.ac.jp',  '停止ユーザ', '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, false, NULL)
    ON CONFLICT (mail) DO NOTHING;

-- パスワードリセットトークン（有効なものと期限切れのもの）
INSERT INTO reset_tokens (token, expired_date, user_id)
SELECT v.token, current_timestamp + v.valid_for, u.id
FROM (VALUES
          ('sample-reset-token-valid',   interval '1 hour', 'user1@morijyobi.ac.jp'),
          ('sample-reset-token-expired', interval '-1 day', 'user2@morijyobi.ac.jp')
     ) AS v(token, valid_for, mail)
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (token) DO NOTHING;

-- 問題（最後の1問だけ承認待ち）
INSERT INTO questions (name, difficulty, notes, statement, explanation_input, explanation_output, is_draft, is_approved, created_user_id)
SELECT v.name, d.id, v.notes, v.statement, v.explanation_input, v.explanation_output, false, v.is_approved, u.id
FROM (VALUES
          ('A+B', '初級', '入出力の練習用',
           '2つの整数 A, B が与えられます。A と B の和を出力してください。',
           '1行目に、半角スペース区切りで整数 A, B が与えられます。',
           'A + B の値を1行で出力してください。',
           true),
          ('FizzBuzz', '初級', '条件分岐とループの練習用',
           '1 から N までの整数を順に出力してください。ただし、3の倍数のときは Fizz、5の倍数のときは Buzz、3と5の両方の倍数のときは FizzBuzz を数の代わりに出力してください。',
           '1行目に整数 N が与えられます。',
           '1 から N までについて、1行に1つずつ出力してください。',
           true),
          ('素数判定', '中級', '試し割りで解ける',
           '整数 N が素数かどうかを判定してください。',
           '1行目に整数 N が与えられます。',
           'N が素数なら Yes、そうでなければ No を出力してください。',
           true),
          ('最長共通部分列', '上級', '動的計画法の問題。承認待ち',
           '2つの文字列 S, T の最長共通部分列の長さを求めてください。',
           '1行目に文字列 S、2行目に文字列 T が与えられます。',
           '最長共通部分列の長さを1行で出力してください。',
           false)
     ) AS v(name, difficulty_name, notes, statement, explanation_input, explanation_output, is_approved)
         JOIN difficulty d ON d.name = v.difficulty_name
         JOIN users u ON u.mail = 'organizer@morijyobi.ac.jp'
    ON CONFLICT (name) DO NOTHING;

-- 問題文のセクション
INSERT INTO sections (question_id, name, content, display_order)
SELECT q.id, v.name, v.content, v.display_order
FROM (VALUES
          ('A+B',      '制約', '-10^9 <= A, B <= 10^9', 1),
          ('A+B',      '補足', 'Java など桁あふれのある言語では long 型を使うと安全です。', 2),
          ('FizzBuzz', '制約', '1 <= N <= 100', 1),
          ('素数判定', '制約', '1 <= N <= 10^9', 1),
          ('素数判定', 'ヒント', '2 から √N までの整数で割り切れるかを調べれば十分です。', 2),
          ('最長共通部分列', '制約', '1 <= |S|, |T| <= 1000', 1)
     ) AS v(question_name, name, content, display_order)
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, display_order) DO NOTHING;

-- 問題の画像（DB上の行のみ。画像ファイル自体は存在しない）
INSERT INTO question_images (question_id, name, title, mimetype, created_user_id)
SELECT q.id, 'b0000000-0000-4000-8000-000000000001'::uuid, 'fizzbuzz_example.png', 'image/png', u.id
FROM questions q
         JOIN users u ON u.mail = 'organizer@morijyobi.ac.jp'
WHERE q.name = 'FizzBuzz'
    ON CONFLICT (name) DO NOTHING;

-- テストケース（is_sample = true は問題文にも表示される）
INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)
SELECT q.id, v.stdin, v.expected_output, v.is_sample, v.display_order
FROM (VALUES
          ('A+B', E'3 5\n',                    E'8\n',           true,  1),
          ('A+B', E'10 20\n',                  E'30\n',          true,  2),
          ('A+B', E'-7 4\n',                   E'-3\n',          false, 3),
          ('A+B', E'0 0\n',                    E'0\n',           false, 4),
          ('A+B', E'1000000000 1000000000\n',  E'2000000000\n',  false, 5),

          ('FizzBuzz', E'5\n',  E'1\n2\nFizz\n4\nBuzz\n', true, 1),
          ('FizzBuzz', E'15\n', E'1\n2\nFizz\n4\nBuzz\nFizz\n7\n8\nFizz\nBuzz\n11\nFizz\n13\n14\nFizzBuzz\n', true, 2),
          ('FizzBuzz', E'1\n',  E'1\n',                  false, 3),
          ('FizzBuzz', E'3\n',  E'1\n2\nFizz\n',         false, 4),

          ('素数判定', E'2\n',          E'Yes\n', true,  1),
          ('素数判定', E'15\n',         E'No\n',  true,  2),
          ('素数判定', E'1\n',          E'No\n',  false, 3),
          ('素数判定', E'97\n',         E'Yes\n', false, 4),
          ('素数判定', E'561\n',        E'No\n',  false, 5),
          ('素数判定', E'1000000007\n', E'Yes\n', false, 6),

          ('最長共通部分列', E'abcde\nace\n',        E'3\n', true,  1),
          ('最長共通部分列', E'abc\ndef\n',          E'0\n', false, 2),
          ('最長共通部分列', E'AGGTAB\nGXTXAYB\n',   E'4\n', false, 3)
     ) AS v(question_name, stdin, expected_output, is_sample, display_order)
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, display_order) DO NOTHING;

-- 模範解答（承認済みの3問のみ）
INSERT INTO model_answers (question_id, language_id, answer, created_user_id)
SELECT q.id, l.id, v.answer, u.id
FROM (VALUES
          ('A+B', 'Python',
           'a, b = map(int, input().split())
           print(a + b)'),
          ('A+B', 'Java',
           'import java.util.Scanner;

           public class Main {
               public static void main(String[] args) {
                   Scanner sc = new Scanner(System.in);
                   long a = sc.nextLong();
                   long b = sc.nextLong();
                   System.out.println(a + b);
               }
           }'),
          ('FizzBuzz', 'Python',
           'n = int(input())
           for i in range(1, n + 1):
               if i % 15 == 0:
                   print("FizzBuzz")
               elif i % 3 == 0:
                   print("Fizz")
               elif i % 5 == 0:
                   print("Buzz")
               else:
                   print(i)'),
          ('素数判定', 'Python',
           'n = int(input())
           if n < 2:
               print("No")
           else:
               is_prime = True
               i = 2
               while i * i <= n:
                   if n % i == 0:
                       is_prime = False
                       break
                   i += 1
               print("Yes" if is_prime else "No")')
     ) AS v(question_name, language_name, answer)
         JOIN questions q ON q.name = v.question_name
         JOIN languages l ON l.name = v.language_name
         JOIN users u ON u.mail = 'organizer@morijyobi.ac.jp'
WHERE NOT EXISTS (
    SELECT 1 FROM model_answers m WHERE m.question_id = q.id AND m.language_id = l.id
);

-- 問題文のテンプレート
INSERT INTO templates (name, description, difficulty, display_order, created_user_id)
SELECT v.name, v.description, d.id, v.display_order, u.id
FROM (VALUES
          ('入出力の基本（初級）',     '入出力と基本的な制御構文を扱う問題向けのテンプレートです。', '初級', 1),
          ('アルゴリズム基礎（中級）', '計算量を意識する問題向けのテンプレートです。',               '中級', 2)
     ) AS v(name, description, difficulty_name, display_order)
         JOIN difficulty d ON d.name = v.difficulty_name
         JOIN users u ON u.mail = 'admin@morijyobi.ac.jp'
    ON CONFLICT (display_order) DO NOTHING;

-- テンプレートのセクション
INSERT INTO template_sections (template_id, name, content, display_order)
SELECT t.id, v.name, v.content, v.display_order
FROM (VALUES
          ('入出力の基本（初級）', 1, '問題文', 'ここに問題の内容を書いてください。', 1),
          ('入出力の基本（初級）', 1, '入力',   '入力の形式を書いてください。',         2),
          ('入出力の基本（初級）', 1, '出力',   '出力の形式を書いてください。',         3),
          ('アルゴリズム基礎（中級）', 2, '問題文', 'ここに問題の内容を書いてください。',       1),
          ('アルゴリズム基礎（中級）', 2, '入力',   '入力の形式を書いてください。',             2),
          ('アルゴリズム基礎（中級）', 2, '出力',   '出力の形式を書いてください。',             3),
          ('アルゴリズム基礎（中級）', 2, '制約',   '入力値の範囲を書いてください。',           4),
          ('アルゴリズム基礎（中級）', 2, 'ヒント', '想定する解法のヒントを書いてください。',   5)
     ) AS v(template_name, template_order, name, content, display_order)
         JOIN templates t ON t.name = v.template_name AND t.display_order = v.template_order
    ON CONFLICT (template_id, display_order) DO NOTHING;

-- 承認リクエスト（レビュー済み1件・未レビュー1件）
INSERT INTO requests (description, reviewed_user_id, reviewed_at)
SELECT '【サンプル】承認リクエスト（レビュー済み）', u.id, current_timestamp - interval '40 days'
FROM users u
WHERE u.mail = 'admin@morijyobi.ac.jp'
  AND NOT EXISTS (SELECT 1 FROM requests WHERE description = '【サンプル】承認リクエスト（レビュー済み）');

INSERT INTO requests (description)
SELECT '【サンプル】承認リクエスト（未レビュー）'
    WHERE NOT EXISTS (SELECT 1 FROM requests WHERE description = '【サンプル】承認リクエスト（未レビュー）');

-- リクエストに含まれる問題
INSERT INTO request_questions (question_id, request_id, question_status, review_reason)
SELECT q.id, r.id, v.question_status, v.review_reason
FROM (VALUES
          ('【サンプル】承認リクエスト（レビュー済み）', 'A+B',            'approved',     '問題なし'),
          ('【サンプル】承認リクエスト（レビュー済み）', 'FizzBuzz',       'approved',     '問題なし'),
          ('【サンプル】承認リクエスト（レビュー済み）', '素数判定',       'approved',     'テストケースが十分'),
          ('【サンプル】承認リクエスト（未レビュー）',   '最長共通部分列', 'not_reviewed', NULL)
     ) AS v(request_description, question_name, question_status, review_reason)
         JOIN requests r ON r.description = v.request_description
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, request_id) DO NOTHING;

-- 大会（終了済み・開催中・開催前の非公開）。制限時間は分と想定
INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, status, url, is_published)
VALUES
    ('第1回 サンプル大会',           current_timestamp - interval '30 days',    '終了済みの大会のサンプルです。',   60, 10,   'after',   'a0000000-0000-4000-8000-000000000001', true),
    ('第2回 サンプル大会',           current_timestamp - interval '30 minutes', '開催中の大会のサンプルです。',     90, 15,   'ongoing', 'a0000000-0000-4000-8000-000000000002', true),
    ('第3回 サンプル大会（非公開）', current_timestamp + interval '14 days',    '開催前・非公開の大会のサンプルです。', 60, NULL, 'before',  'a0000000-0000-4000-8000-000000000003', false)
    ON CONFLICT (url) DO NOTHING;

-- 大会の出題問題
INSERT INTO question_list (tournament_id, question_id, question_order)
SELECT t.id, q.id, v.question_order
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000001', 'A+B',      1),
          ('a0000000-0000-4000-8000-000000000001', 'FizzBuzz', 2),
          ('a0000000-0000-4000-8000-000000000001', '素数判定', 3),
          ('a0000000-0000-4000-8000-000000000002', 'A+B',      1),
          ('a0000000-0000-4000-8000-000000000002', 'FizzBuzz', 2),
          ('a0000000-0000-4000-8000-000000000003', 'FizzBuzz', 1),
          ('a0000000-0000-4000-8000-000000000003', '素数判定', 2)
     ) AS v(url, question_name, question_order)
         JOIN tournaments t ON t.url = v.url
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT DO NOTHING;

-- 大会へのエントリー
INSERT INTO entry_users (user_id, tournament_id)
SELECT u.id, t.id
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000001', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000001', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000001', 'user3@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000002', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000002', 'user2@morijyobi.ac.jp')
     ) AS v(url, mail)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (user_id, tournament_id) DO NOTHING;

-- 利用者ごとの問題の閲覧・提出
-- answer が NULL で言語を指定した行は、その言語の模範解答を提出した扱いにする
-- opened / submitted は大会開始からの経過分。submitted が NULL の行は未提出
INSERT INTO users_questions (user_id, question_id, tournament_id, answer, language_id, score, opened_at, submitted_at)
SELECT u.id, q.id, t.id,
       COALESCE(v.answer, (SELECT m.answer FROM model_answers m WHERE m.question_id = q.id AND m.language_id = l.id)),
       l.id, CASE WHEN v.submitted IS NOT NULL THEN v.score END, -- 未提出なら NULL（未計算）
       t.date + v.opened * interval '1 minute',
    t.date + v.submitted * interval '1 minute'
FROM (VALUES
    ('user1@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000001', NULL, 'Python', 100,  1,  5),
    ('user1@morijyobi.ac.jp', 'FizzBuzz', 'a0000000-0000-4000-8000-000000000001', NULL, 'Python', 100,  5, 15),
    ('user1@morijyobi.ac.jp', '素数判定', 'a0000000-0000-4000-8000-000000000001', NULL, 'Python', 100, 15, 35),
    ('user2@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000001', NULL, 'Python', 100,  2,  8),
    ('user2@morijyobi.ac.jp', 'FizzBuzz', 'a0000000-0000-4000-8000-000000000001',
    'n = int(input())
    for i in range(1, n + 1):
        if i % 3 == 0:
            print("Fizz")
        elif i % 5 == 0:
            print("Buzz")
        else:
            print(i)', 'Python', 75, 8, 25),
    ('user2@morijyobi.ac.jp', '素数判定', 'a0000000-0000-4000-8000-000000000001', NULL, NULL, 0, 25, NULL),
    ('user3@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000001',
    'public class Main {
        public static void main(String[] args) {
            System.out.println("hello")
        }
    }', 'Java', 0, 3, 12),
    ('user1@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000002', NULL, 'Python', 100,  5, 12),
    ('user1@morijyobi.ac.jp', 'FizzBuzz', 'a0000000-0000-4000-8000-000000000002', NULL, NULL, 0, 13, NULL),
    ('user2@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000002', NULL, NULL, 0,  6, NULL)
    ) AS v(mail, question_name, url, answer, language_name, score, opened, submitted)
    JOIN users u ON u.mail = v.mail
    JOIN questions q ON q.name = v.question_name
    JOIN tournaments t ON t.url = v.url
    LEFT JOIN languages l ON l.name = v.language_name
    ON CONFLICT (user_id, question_id, tournament_id) DO NOTHING;

-- テストケースごとの採点結果：全テストケース正解（judge0 の status_id 3 = Accepted）
INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id, stdout, judged_at)
SELECT uq.id, tc.id, gen_random_uuid()::text, 3, tc.expected_output, uq.submitted_at + interval '3 seconds'
FROM users_questions uq
    JOIN users u ON u.id = uq.user_id
    JOIN questions q ON q.id = uq.question_id
    JOIN tournaments t ON t.id = uq.tournament_id
    JOIN testcases tc ON tc.question_id = q.id
    JOIN (VALUES
    ('a0000000-0000-4000-8000-000000000001', 'user1@morijyobi.ac.jp', 'A+B'),
    ('a0000000-0000-4000-8000-000000000001', 'user1@morijyobi.ac.jp', 'FizzBuzz'),
    ('a0000000-0000-4000-8000-000000000001', 'user1@morijyobi.ac.jp', '素数判定'),
    ('a0000000-0000-4000-8000-000000000001', 'user2@morijyobi.ac.jp', 'A+B'),
    ('a0000000-0000-4000-8000-000000000002', 'user1@morijyobi.ac.jp', 'A+B')
    ) AS v(url, mail, question_name)
    ON v.url = t.url AND v.mail = u.mail AND v.question_name = q.name
    ON CONFLICT (users_question_id, testcase_id) DO NOTHING;

-- テストケースごとの採点結果：user2 の FizzBuzz は2番目のテストケースだけ不正解（status_id 4 = Wrong Answer）
INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id, stdout, judged_at)
SELECT uq.id, tc.id, gen_random_uuid()::text,
    CASE WHEN tc.display_order = 2 THEN 4 ELSE 3 END,
       CASE WHEN tc.display_order = 2
                THEN E'1\n2\nFizz\n4\nBuzz\nFizz\n7\n8\nFizz\nBuzz\n11\nFizz\n13\n14\nFizz\n'
            ELSE tc.expected_output END,
       uq.submitted_at + interval '3 seconds'
FROM users_questions uq
    JOIN users u ON u.id = uq.user_id
    JOIN questions q ON q.id = uq.question_id
    JOIN tournaments t ON t.id = uq.tournament_id
    JOIN testcases tc ON tc.question_id = q.id
WHERE t.url = 'a0000000-0000-4000-8000-000000000001'
  AND u.mail = 'user2@morijyobi.ac.jp'
  AND q.name = 'FizzBuzz'
ON CONFLICT (users_question_id, testcase_id) DO NOTHING;

-- テストケースごとの採点結果：user3 の A+B はコンパイルエラー（status_id 6 = Compilation Error）
INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id, stdout, stderr, compile_output, judged_at)
SELECT uq.id, tc.id, gen_random_uuid()::text, 6, NULL, NULL,
       'Main.java:3: error: '';'' expected',
       uq.submitted_at + interval '3 seconds'
FROM users_questions uq
    JOIN users u ON u.id = uq.user_id
    JOIN questions q ON q.id = uq.question_id
    JOIN tournaments t ON t.id = uq.tournament_id
    JOIN testcases tc ON tc.question_id = q.id
WHERE t.url = 'a0000000-0000-4000-8000-000000000001'
  AND u.mail = 'user3@morijyobi.ac.jp'
  AND q.name = 'A+B'
ON CONFLICT (users_question_id, testcase_id) DO NOTHING;

-- 大会ごとの順位（score は各問題100点満点・正解テストケースの割合で按分した想定）
INSERT INTO rankings (tournament_id, user_id, score, number_of_questions, is_published)
SELECT t.id, u.id, v.score, v.number_of_questions, v.is_published
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000001', 'user1@morijyobi.ac.jp', 300, 3, true),
          ('a0000000-0000-4000-8000-000000000001', 'user2@morijyobi.ac.jp', 175, 1, true),
          ('a0000000-0000-4000-8000-000000000001', 'user3@morijyobi.ac.jp',   0, 0, true),
          ('a0000000-0000-4000-8000-000000000002', 'user1@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-000000000002', 'user2@morijyobi.ac.jp',   0, 0, false)
     ) AS v(url, mail, score, number_of_questions, is_published)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (tournament_id, user_id) DO NOTHING;

-- 新規登録メール用のトークン（未使用・使用済み・期限切れ）。token_hash は元の文字列の SHA-256
INSERT INTO email_verification_tokens (email, token_hash, expires_at, used_at)
VALUES
    ('new-pending@morijyobi.ac.jp',
     encode(sha256('sample-verification-token-pending'::bytea), 'hex'),
     current_timestamp + interval '24 hours', NULL),
    ('new-used@morijyobi.ac.jp',
     encode(sha256('sample-verification-token-used'::bytea), 'hex'),
     current_timestamp + interval '23 hours', current_timestamp - interval '1 hour'),
    ('new-expired@morijyobi.ac.jp',
     encode(sha256('sample-verification-token-expired'::bytea), 'hex'),
     current_timestamp - interval '1 day', NULL)
    ON CONFLICT (token_hash) DO NOTHING;
-- ============================================================
-- 追加の開発・動作確認用サンプルデータ（本番では流さないこと）
-- data.sql の末尾（既存のサンプルデータの後ろ）に貼り付ける
-- 既存の「難易度」「対応言語」「利用者」「問題」を参照するので、必ずその後ろに置く
-- どの行も固有キーが同じ行があれば何もしないので、何度流しても既存の行は変わらない
-- パスワードは既存のサンプルと同じ Password123!
-- ============================================================

-- 利用者（大会管理者1人・利用者7人・停止ユーザ1人）
INSERT INTO users (mail, name, password, is_admin, is_organizer, is_active, authenticated_at)
VALUES
    ('organizer2@morijyobi.ac.jp', '大会管理者2', '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, true,  true,  current_timestamp),
    ('user4@morijyobi.ac.jp',      'ユーザ4',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user5@morijyobi.ac.jp',      'ユーザ5',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user6@morijyobi.ac.jp',      'ユーザ6',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user7@morijyobi.ac.jp',      'ユーザ7',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user8@morijyobi.ac.jp',      'ユーザ8',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user9@morijyobi.ac.jp',      'ユーザ9',     '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  current_timestamp),
    ('user10@morijyobi.ac.jp',     'ユーザ10',    '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, true,  NULL),
    ('inactive2@morijyobi.ac.jp',  '停止ユーザ2', '$2a$10$18FQ0uVULMvmgFkC4ynVp.JFApHedogTQahtFtjF9YZ8htLOMIhWu', false, false, false, NULL)
    ON CONFLICT (mail) DO NOTHING;

-- 問題（承認済み8問・承認待ち1問・下書き1問）
INSERT INTO questions (name, difficulty, notes, statement, explanation_input, explanation_output, is_draft, is_approved, created_user_id)
SELECT v.name, d.id, v.notes, v.statement, v.explanation_input, v.explanation_output, v.is_draft, v.is_approved, u.id
FROM (VALUES
          ('偶数か奇数か', '初級', '剰余演算の練習用',
           '整数 N が与えられます。N が偶数なら Even、奇数なら Odd を出力してください。',
           '1行目に整数 N が与えられます。',
           'Even または Odd を1行で出力してください。',
           false, true, 'organizer@morijyobi.ac.jp'),
          ('最大値', '初級', '配列とループの練習用',
           'N 個の整数が与えられます。その中の最大値を出力してください。',
           '1行目に整数 N、2行目に半角スペース区切りで N 個の整数 a_1, ..., a_N が与えられます。',
           '最大値を1行で出力してください。',
           false, true, 'organizer@morijyobi.ac.jp'),
          ('階乗', '初級', 'ループまたは再帰の練習用',
           '整数 N が与えられます。N の階乗 N! を出力してください。',
           '1行目に整数 N が与えられます。',
           'N! の値を1行で出力してください。',
           false, true, 'organizer2@morijyobi.ac.jp'),
          ('回文判定', '中級', '文字列操作の練習用',
           '文字列 S が回文かどうかを判定してください。',
           '1行目に文字列 S が与えられます。',
           'S が回文なら Yes、そうでなければ No を出力してください。',
           false, true, 'organizer@morijyobi.ac.jp'),
          ('最大公約数', '中級', 'ユークリッドの互除法で解ける',
           '2つの正の整数 A, B の最大公約数を求めてください。',
           '1行目に、半角スペース区切りで整数 A, B が与えられます。',
           '最大公約数を1行で出力してください。',
           false, true, 'organizer2@morijyobi.ac.jp'),
          ('約数の個数', '中級', '計算量を意識する問題',
           '正の整数 N の約数の個数を求めてください。',
           '1行目に整数 N が与えられます。',
           'N の約数の個数を1行で出力してください。',
           false, true, 'organizer2@morijyobi.ac.jp'),
          ('ナップサック問題', '上級', '動的計画法の定番問題',
           'N 個の品物があり、i 番目の品物の重さは w_i、価値は v_i です。重さの合計が W 以下になるように品物を選んだとき、価値の合計の最大値を求めてください。各品物は1個まで選べます。',
           '1行目に整数 N, W が半角スペース区切りで与えられます。続く N 行に、i 番目の品物の w_i, v_i が半角スペース区切りで与えられます。',
           '価値の合計の最大値を1行で出力してください。',
           false, true, 'organizer@morijyobi.ac.jp'),
          ('Nクイーン', '超級', '全探索と枝刈りの問題',
           'N×N のマスの盤面に、N 個のクイーンを、どの2つも同じ行・列・斜めに並ばないように置きます。置き方は全部で何通りありますか。',
           '1行目に整数 N が与えられます。',
           '置き方の総数を1行で出力してください。',
           false, true, 'organizer@morijyobi.ac.jp'),
          ('編集距離', '上級', '動的計画法の問題。承認待ち',
           '文字列 S を文字列 T に変換するために必要な最小の操作回数を求めてください。操作は、1文字の挿入・削除・置換のいずれかです。',
           '1行目に文字列 S、2行目に文字列 T が与えられます。',
           '最小の操作回数を1行で出力してください。',
           false, false, 'organizer2@morijyobi.ac.jp'),
          ('文字列の反転', '初級', '下書き。テストケースを追加する予定',
           '文字列 S を前後逆にして出力してください。',
           '1行目に文字列 S が与えられます。',
           '反転した文字列を1行で出力してください。',
           true, false, 'organizer2@morijyobi.ac.jp')
     ) AS v(name, difficulty_name, notes, statement, explanation_input, explanation_output, is_draft, is_approved, creator_mail)
         JOIN difficulty d ON d.name = v.difficulty_name
         JOIN users u ON u.mail = v.creator_mail
    ON CONFLICT (name) DO NOTHING;

-- 問題文のセクション
INSERT INTO sections (question_id, name, content, display_order)
SELECT q.id, v.name, v.content, v.display_order
FROM (VALUES
          ('偶数か奇数か',   '制約', '-10^9 <= N <= 10^9', 1),
          ('最大値',         '制約', '1 <= N <= 1000, -10^9 <= a_i <= 10^9', 1),
          ('階乗',           '制約', '0 <= N <= 10', 1),
          ('階乗',           '補足', '0! は 1 と定義されます。', 2),
          ('回文判定',       '制約', '1 <= |S| <= 1000。S は半角英小文字のみで構成されます。', 1),
          ('回文判定',       '補足', '回文とは、前から読んでも後ろから読んでも同じ文字列のことです。', 2),
          ('最大公約数',     '制約', '1 <= A, B <= 10^9', 1),
          ('最大公約数',     'ヒント', 'ユークリッドの互除法を使うと高速に求められます。', 2),
          ('約数の個数',     '制約', '1 <= N <= 10^6', 1),
          ('約数の個数',     'ヒント', '約数は √N を境に、2つずつ対になっています。', 2),
          ('ナップサック問題', '制約', '1 <= N <= 100, 1 <= W <= 10000, 1 <= w_i, v_i <= 1000', 1),
          ('ナップサック問題', 'ヒント', '動的計画法で、重さごとの価値の最大値を更新していきます。', 2),
          ('Nクイーン',      '制約', '1 <= N <= 8', 1),
          ('編集距離',       '制約', '1 <= |S|, |T| <= 1000', 1),
          ('文字列の反転',   '制約', '1 <= |S| <= 100', 1)
     ) AS v(question_name, name, content, display_order)
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, display_order) DO NOTHING;

-- テストケース（is_sample = true は問題文にも表示される）
INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)
SELECT q.id, v.stdin, v.expected_output, v.is_sample, v.display_order
FROM (VALUES
          ('偶数か奇数か', E'4\n',          E'Even\n', true,  1),
          ('偶数か奇数か', E'7\n',          E'Odd\n',  true,  2),
          ('偶数か奇数か', E'0\n',          E'Even\n', false, 3),
          ('偶数か奇数か', E'-3\n',         E'Odd\n',  false, 4),
          ('偶数か奇数か', E'1000000000\n', E'Even\n', false, 5),

          ('最大値', E'5\n3 1 4 1 5\n',   E'5\n',  true,  1),
          ('最大値', E'3\n-1 -5 -2\n',    E'-1\n', true,  2),
          ('最大値', E'1\n42\n',          E'42\n', false, 3),
          ('最大値', E'4\n7 7 7 7\n',     E'7\n',  false, 4),

          ('階乗', E'5\n',  E'120\n',     true,  1),
          ('階乗', E'0\n',  E'1\n',       true,  2),
          ('階乗', E'1\n',  E'1\n',       false, 3),
          ('階乗', E'10\n', E'3628800\n', false, 4),

          ('回文判定', E'level\n', E'Yes\n', true,  1),
          ('回文判定', E'hello\n', E'No\n',  true,  2),
          ('回文判定', E'a\n',     E'Yes\n', false, 3),
          ('回文判定', E'abba\n',  E'Yes\n', false, 4),
          ('回文判定', E'abca\n',  E'No\n',  false, 5),

          ('最大公約数', E'12 18\n',                E'6\n',         true,  1),
          ('最大公約数', E'7 13\n',                 E'1\n',         true,  2),
          ('最大公約数', E'100 75\n',               E'25\n',        false, 3),
          ('最大公約数', E'1000000000 500000000\n', E'500000000\n', false, 4),

          ('約数の個数', E'12\n',      E'6\n',  true,  1),
          ('約数の個数', E'1\n',       E'1\n',  true,  2),
          ('約数の個数', E'97\n',      E'2\n',  false, 3),
          ('約数の個数', E'100\n',     E'9\n',  false, 4),
          ('約数の個数', E'1000000\n', E'49\n', false, 5),

          ('ナップサック問題', E'3 8\n3 30\n4 50\n5 60\n',     E'90\n', true,  1),
          ('ナップサック問題', E'1 1\n2 10\n',                 E'0\n',  false, 2),
          ('ナップサック問題', E'4 5\n2 3\n1 2\n3 4\n2 2\n',   E'7\n',  false, 3),

          ('Nクイーン', E'4\n', E'2\n',  true,  1),
          ('Nクイーン', E'6\n', E'4\n',  true,  2),
          ('Nクイーン', E'1\n', E'1\n',  false, 3),
          ('Nクイーン', E'5\n', E'10\n', false, 4),
          ('Nクイーン', E'8\n', E'92\n', false, 5),

          ('編集距離', E'kitten\nsitting\n',      E'3\n', true,  1),
          ('編集距離', E'abc\nabc\n',             E'0\n', false, 2),
          ('編集距離', E'a\nb\n',                 E'1\n', false, 3),
          ('編集距離', E'intention\nexecution\n', E'5\n', false, 4),

          ('文字列の反転', E'abc\n', E'cba\n', true,  1),
          ('文字列の反転', E'a\n',   E'a\n',   false, 2)
     ) AS v(question_name, stdin, expected_output, is_sample, display_order)
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, display_order) DO NOTHING;

-- 模範解答（承認済みの問題のみ）。改行は \n で書き、先頭に余計な空白が入らないようにする
INSERT INTO model_answers (question_id, language_id, answer, created_user_id)
SELECT q.id, l.id, v.answer, u.id
FROM (VALUES
          ('偶数か奇数か', 'Python',
           E'n = int(input())\nprint("Even" if n % 2 == 0 else "Odd")'),
          ('偶数か奇数か', 'JavaScript',
           E'const n = parseInt(require("fs").readFileSync(0, "utf8").trim());\nconsole.log(n % 2 === 0 ? "Even" : "Odd");'),
          ('最大値', 'Python',
           E'n = int(input())\na = list(map(int, input().split()))\nprint(max(a))'),
          ('階乗', 'Python',
           E'import math\nn = int(input())\nprint(math.factorial(n))'),
          ('回文判定', 'Python',
           E's = input().strip()\nprint("Yes" if s == s[::-1] else "No")'),
          ('最大公約数', 'Python',
           E'import math\na, b = map(int, input().split())\nprint(math.gcd(a, b))'),
          ('約数の個数', 'Python',
           E'n = int(input())\ncount = 0\ni = 1\nwhile i * i <= n:\n    if n % i == 0:\n        count += 1\n        if i != n // i:\n            count += 1\n    i += 1\nprint(count)'),
          ('ナップサック問題', 'Python',
           E'n, w = map(int, input().split())\ndp = [0] * (w + 1)\nfor _ in range(n):\n    wi, vi = map(int, input().split())\n    for j in range(w, wi - 1, -1):\n        dp[j] = max(dp[j], dp[j - wi] + vi)\nprint(dp[w])'),
          ('Nクイーン', 'Python',
           E'n = int(input())\n\ndef solve(row, cols, d1, d2):\n    if row == n:\n        return 1\n    total = 0\n    for c in range(n):\n        if c in cols or (row - c) in d1 or (row + c) in d2:\n            continue\n        total += solve(row + 1, cols | {c}, d1 | {row - c}, d2 | {row + c})\n    return total\n\nprint(solve(0, set(), set(), set()))')
     ) AS v(question_name, language_name, answer)
         JOIN questions q ON q.name = v.question_name
         JOIN languages l ON l.name = v.language_name
         JOIN users u ON u.mail = 'organizer@morijyobi.ac.jp'
WHERE NOT EXISTS (
    SELECT 1 FROM model_answers m WHERE m.question_id = q.id AND m.language_id = l.id
);

-- 問題文のテンプレート（上級）
INSERT INTO templates (name, description, difficulty, display_order, created_user_id)
SELECT v.name, v.description, d.id, v.display_order, u.id
FROM (VALUES
          ('応用アルゴリズム（上級）', '動的計画法や全探索など、発展的な問題向けのテンプレートです。', '上級', 3)
     ) AS v(name, description, difficulty_name, display_order)
         JOIN difficulty d ON d.name = v.difficulty_name
         JOIN users u ON u.mail = 'admin@morijyobi.ac.jp'
    ON CONFLICT (display_order) DO NOTHING;

INSERT INTO template_sections (template_id, name, content, display_order)
SELECT t.id, v.name, v.content, v.display_order
FROM (VALUES
          ('応用アルゴリズム（上級）', 3, '問題文', 'ここに問題の内容を書いてください。',           1),
          ('応用アルゴリズム（上級）', 3, '入力',   '入力の形式を書いてください。',                 2),
          ('応用アルゴリズム（上級）', 3, '出力',   '出力の形式を書いてください。',                 3),
          ('応用アルゴリズム（上級）', 3, '制約',   '入力値の範囲と、想定する計算量を書いてください。', 4),
          ('応用アルゴリズム（上級）', 3, 'ヒント', '想定する解法のヒントを書いてください。',       5),
          ('応用アルゴリズム（上級）', 3, '補足',   '注意点や用語の説明を書いてください。',         6)
     ) AS v(template_name, template_order, name, content, display_order)
         JOIN templates t ON t.name = v.template_name AND t.display_order = v.template_order
    ON CONFLICT (template_id, display_order) DO NOTHING;

-- 承認リクエスト（レビュー済み1件・未レビュー1件）
INSERT INTO requests (description, reviewed_user_id, reviewed_at)
SELECT '【サンプル】承認リクエスト（レビュー済み・追加分）', u.id, current_timestamp - interval '100 days'
FROM users u
WHERE u.mail = 'admin@morijyobi.ac.jp'
  AND NOT EXISTS (SELECT 1 FROM requests WHERE description = '【サンプル】承認リクエスト（レビュー済み・追加分）');

INSERT INTO requests (description)
SELECT '【サンプル】承認リクエスト（未レビュー・2件目）'
    WHERE NOT EXISTS (SELECT 1 FROM requests WHERE description = '【サンプル】承認リクエスト（未レビュー・2件目）');

INSERT INTO request_questions (question_id, request_id, question_status, review_reason)
SELECT q.id, r.id, v.question_status, v.review_reason
FROM (VALUES
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', '偶数か奇数か',   'approved', '問題なし'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', '最大値',         'approved', '問題なし'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', '階乗',           'approved', '補足の説明が丁寧'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', '回文判定',       'approved', '問題なし'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', '最大公約数',     'approved', 'ヒントが適切'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', '約数の個数',     'approved', 'テストケースが十分'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', 'ナップサック問題', 'approved', '難易度が適切'),
          ('【サンプル】承認リクエスト（レビュー済み・追加分）', 'Nクイーン',      'approved', '問題なし'),
          ('【サンプル】承認リクエスト（未レビュー・2件目）',   '編集距離',       'not_reviewed', NULL)
     ) AS v(request_description, question_name, question_status, review_reason)
         JOIN requests r ON r.description = v.request_description
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, request_id) DO NOTHING;

-- 大会（終了済み3件・開催前2件）。制限時間は分と想定
INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, status, url, is_published)
VALUES
    ('春の初心者大会',                 current_timestamp - interval '90 days', '初級問題だけで行った大会のサンプルです。',                 60,  10,   'after',  'a0000000-0000-4000-8000-000000000004', true),
    ('夏のアルゴリズム大会',           current_timestamp - interval '60 days', '中級・上級問題を出題した大会のサンプルです。',             120, 15,   'after',  'a0000000-0000-4000-8000-000000000005', true),
    ('先週の大会（結果未公開）',       current_timestamp - interval '7 days',  '終了済みで、結果がまだ公開されていない大会のサンプルです。', 90,  10,   'after',  'a0000000-0000-4000-8000-000000000006', true),
    ('第7回 サンプル大会（参加受付中）', current_timestamp + interval '7 days',  '開催前・公開済みの大会のサンプルです。',                     60,  NULL, 'before', 'a0000000-0000-4000-8000-000000000007', true),
    ('第8回 サンプル大会（準備中）',   current_timestamp + interval '30 days', '準備中・非公開の大会のサンプルです。',                       90,  NULL, 'before', 'a0000000-0000-4000-8000-000000000008', false)
    ON CONFLICT (url) DO NOTHING;

-- 大会の出題問題
INSERT INTO question_list (tournament_id, question_id, question_order)
SELECT t.id, q.id, v.question_order
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000004', '偶数か奇数か',     1),
          ('a0000000-0000-4000-8000-000000000004', '最大値',           2),
          ('a0000000-0000-4000-8000-000000000004', '階乗',             3),
          ('a0000000-0000-4000-8000-000000000005', '回文判定',         1),
          ('a0000000-0000-4000-8000-000000000005', '最大公約数',       2),
          ('a0000000-0000-4000-8000-000000000005', '約数の個数',       3),
          ('a0000000-0000-4000-8000-000000000005', 'ナップサック問題', 4),
          ('a0000000-0000-4000-8000-000000000006', '最大値',           1),
          ('a0000000-0000-4000-8000-000000000006', '素数判定',         2),
          ('a0000000-0000-4000-8000-000000000006', '最大公約数',       3),
          ('a0000000-0000-4000-8000-000000000007', '偶数か奇数か',     1),
          ('a0000000-0000-4000-8000-000000000007', 'FizzBuzz',         2),
          ('a0000000-0000-4000-8000-000000000007', '回文判定',         3),
          ('a0000000-0000-4000-8000-000000000008', 'ナップサック問題', 1),
          ('a0000000-0000-4000-8000-000000000008', 'Nクイーン',        2)
     ) AS v(url, question_name, question_order)
         JOIN tournaments t ON t.url = v.url
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT DO NOTHING;

-- 大会へのエントリー（開催中の第2回にも追加）
INSERT INTO entry_users (user_id, tournament_id)
SELECT u.id, t.id
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000002', 'user4@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000002', 'user5@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000002', 'user6@morijyobi.ac.jp'),

          ('a0000000-0000-4000-8000-000000000004', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000004', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000004', 'user3@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000004', 'user4@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000004', 'user5@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000004', 'user6@morijyobi.ac.jp'),

          ('a0000000-0000-4000-8000-000000000005', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000005', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000005', 'user4@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000005', 'user5@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000005', 'user6@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000005', 'user7@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000005', 'user8@morijyobi.ac.jp'),

          ('a0000000-0000-4000-8000-000000000006', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000006', 'user3@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000006', 'user5@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000006', 'user7@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000006', 'user9@morijyobi.ac.jp'),

          ('a0000000-0000-4000-8000-000000000007', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000007', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000007', 'user9@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000007', 'user10@morijyobi.ac.jp')
     ) AS v(url, mail)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (user_id, tournament_id) DO NOTHING;

-- 利用者ごとの問題の閲覧・提出
-- answer が NULL で言語を指定した行は、その言語の模範解答を提出した扱いにする
-- opened / submitted は大会開始からの経過分。submitted が NULL の行は未提出
-- score は 100 点満点。下の採点結果は、score に応じた個数のテストケースを正解にする
INSERT INTO users_questions (user_id, question_id, tournament_id, answer, language_id, score, opened_at, submitted_at)
SELECT u.id, q.id, t.id,
       COALESCE(v.answer, (SELECT m.answer FROM model_answers m WHERE m.question_id = q.id AND m.language_id = l.id)),
       l.id, CASE WHEN v.submitted IS NOT NULL THEN v.score END, -- 未提出なら NULL（未計算）
       t.date + v.opened * interval '1 minute',
    t.date + v.submitted * interval '1 minute'
FROM (VALUES
    -- 第2回（開催中）の追加分
    ('user4@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000002', NULL, 'Python', 100,  3,  9),
    ('user4@morijyobi.ac.jp', 'FizzBuzz', 'a0000000-0000-4000-8000-000000000002', NULL, 'Python', 100,  9, 24),
    ('user5@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000002', NULL, 'Python', 100,  4, 14),
    ('user6@morijyobi.ac.jp', 'A+B',      'a0000000-0000-4000-8000-000000000002', NULL, NULL,       0,  5, NULL),

    -- 春の初心者大会（初級のみ）
    ('user1@morijyobi.ac.jp', '偶数か奇数か', 'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  1,  3),
    ('user1@morijyobi.ac.jp', '最大値',       'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  3,  8),
    ('user1@morijyobi.ac.jp', '階乗',         'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  8, 15),
    ('user2@morijyobi.ac.jp', '偶数か奇数か', 'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  2,  5),
    ('user2@morijyobi.ac.jp', '最大値',       'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  5, 12),
    ('user2@morijyobi.ac.jp', '階乗',         'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100, 12, 25),
    ('user3@morijyobi.ac.jp', '偶数か奇数か', 'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  1,  4),
    ('user3@morijyobi.ac.jp', '最大値',       'a0000000-0000-4000-8000-000000000004',
    E'n = int(input())\na = list(map(int, input().split()))\nprint(a[0])', 'Python', 50, 4, 20),
    ('user4@morijyobi.ac.jp', '偶数か奇数か', 'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  3, 10),
    ('user4@morijyobi.ac.jp', '最大値',       'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100, 10, 22),
    ('user4@morijyobi.ac.jp', '階乗',         'a0000000-0000-4000-8000-000000000004', NULL, NULL,       0, 22, NULL),
    ('user5@morijyobi.ac.jp', '偶数か奇数か', 'a0000000-0000-4000-8000-000000000004', NULL, 'Python', 100,  2,  9),
    ('user5@morijyobi.ac.jp', '最大値',       'a0000000-0000-4000-8000-000000000004',
    E'n = int(input())\na = list(map(int, input().split()))\nprint(min(a))', 'Python', 0, 9, 30),
    ('user6@morijyobi.ac.jp', '偶数か奇数か', 'a0000000-0000-4000-8000-000000000004', NULL, NULL,       0,  5, NULL),

    -- 夏のアルゴリズム大会（中級・上級）
    ('user1@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100,  2,  10),
    ('user1@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100, 10,  25),
    ('user1@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100, 25,  50),
    ('user1@morijyobi.ac.jp', 'ナップサック問題', 'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100, 50, 100),
    ('user2@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100,  3,  12),
    ('user2@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100, 12,  30),
    ('user2@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100, 30,  70),
    ('user2@morijyobi.ac.jp', 'ナップサック問題', 'a0000000-0000-4000-8000-000000000005',
    E'n, w = map(int, input().split())\ntotal = 0\nfor _ in range(n):\n    wi, vi = map(int, input().split())\n    if wi <= w:\n        total += vi\nprint(total)', 'Python', 50, 70, 115),
    ('user4@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100,  1,   8),
    ('user4@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100,  8,  20),
    ('user4@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-000000000005',
    E'n = int(input())\ncount = 0\nfor i in range(1, n):\n    if n % i == 0:\n        count += 1\nprint(count)', 'Python', 50, 20, 60),
    ('user5@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100,  5,  20),
    ('user5@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000005',
    E'a, b = map(int, input().split())\nprint(min(a, b))', 'Python', 0, 20, 40),
    ('user6@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100,  4,  15),
    ('user6@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000005', NULL, 'Python', 100, 15,  35),
    ('user7@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000005', NULL, NULL,       0,  3, NULL),

    -- 先週の大会（結果未公開）
    ('user2@morijyobi.ac.jp', '最大値',     'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100,  2,  6),
    ('user2@morijyobi.ac.jp', '素数判定',   'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100,  6, 30),
    ('user2@morijyobi.ac.jp', '最大公約数', 'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100, 30, 55),
    ('user3@morijyobi.ac.jp', '最大値',     'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100,  3,  9),
    ('user3@morijyobi.ac.jp', '素数判定',   'a0000000-0000-4000-8000-000000000006', NULL, NULL,       0,  9, NULL),
    ('user5@morijyobi.ac.jp', '最大値',     'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100,  1,  5),
    ('user5@morijyobi.ac.jp', '素数判定',   'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100,  5, 40),
    ('user7@morijyobi.ac.jp', '最大値',     'a0000000-0000-4000-8000-000000000006', NULL, 'Python', 100,  4, 10),
    ('user7@morijyobi.ac.jp', '最大公約数', 'a0000000-0000-4000-8000-000000000006',
    E'a, b = map(int, input().split())\nprint(min(a, b))', 'Python', 50, 10, 50)
    ) AS v(mail, question_name, url, answer, language_name, score, opened, submitted)
    JOIN users u ON u.mail = v.mail
    JOIN questions q ON q.name = v.question_name
    JOIN tournaments t ON t.url = v.url
    LEFT JOIN languages l ON l.name = v.language_name
    ON CONFLICT (user_id, question_id, tournament_id) DO NOTHING;

-- テストケースごとの採点結果
-- 提出済みの行について、score に応じて先頭から順にテストケースを正解（status_id 3 = Accepted）にし、
-- 残りを不正解（status_id 4 = Wrong Answer）にする。score 100 なら全問正解、0 なら全問不正解
-- 既存の大会の行は対象外（第2回は既存の提出が未提出または登録済みなので、重複は何もしない）
INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id, stdout, judged_at)
SELECT uq.id, tc.id, gen_random_uuid()::text,
    CASE WHEN tc.display_order * 100 <= uq.score * cnt.total THEN 3 ELSE 4 END,
       CASE WHEN tc.display_order * 100 <= uq.score * cnt.total THEN tc.expected_output ELSE E'0\n' END,
       uq.submitted_at + interval '3 seconds'
FROM users_questions uq
    JOIN tournaments t ON t.id = uq.tournament_id
    JOIN testcases tc ON tc.question_id = uq.question_id
    JOIN (SELECT question_id, count(*) AS total FROM testcases GROUP BY question_id) cnt
    ON cnt.question_id = uq.question_id
WHERE t.url IN ('a0000000-0000-4000-8000-000000000002',
    'a0000000-0000-4000-8000-000000000004',
    'a0000000-0000-4000-8000-000000000005',
    'a0000000-0000-4000-8000-000000000006')
  AND uq.submitted_at IS NOT NULL
ON CONFLICT (users_question_id, testcase_id) DO NOTHING;

-- 大会ごとの順位（score は問題ごとの点の合計、number_of_questions は満点の問題数）
INSERT INTO rankings (tournament_id, user_id, score, number_of_questions, is_published)
SELECT t.id, u.id, v.score, v.number_of_questions, v.is_published
FROM (VALUES
          -- 第2回（開催中・結果は非公開）の追加分
          ('a0000000-0000-4000-8000-000000000002', 'user4@morijyobi.ac.jp', 200, 2, false),
          ('a0000000-0000-4000-8000-000000000002', 'user5@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-000000000002', 'user6@morijyobi.ac.jp',   0, 0, false),

          -- 春の初心者大会
          ('a0000000-0000-4000-8000-000000000004', 'user1@morijyobi.ac.jp', 300, 3, true),
          ('a0000000-0000-4000-8000-000000000004', 'user2@morijyobi.ac.jp', 300, 3, true),
          ('a0000000-0000-4000-8000-000000000004', 'user3@morijyobi.ac.jp', 150, 1, true),
          ('a0000000-0000-4000-8000-000000000004', 'user4@morijyobi.ac.jp', 200, 2, true),
          ('a0000000-0000-4000-8000-000000000004', 'user5@morijyobi.ac.jp', 100, 1, true),
          ('a0000000-0000-4000-8000-000000000004', 'user6@morijyobi.ac.jp',   0, 0, true),

          -- 夏のアルゴリズム大会
          ('a0000000-0000-4000-8000-000000000005', 'user1@morijyobi.ac.jp', 400, 4, true),
          ('a0000000-0000-4000-8000-000000000005', 'user2@morijyobi.ac.jp', 350, 3, true),
          ('a0000000-0000-4000-8000-000000000005', 'user4@morijyobi.ac.jp', 250, 2, true),
          ('a0000000-0000-4000-8000-000000000005', 'user5@morijyobi.ac.jp', 100, 1, true),
          ('a0000000-0000-4000-8000-000000000005', 'user6@morijyobi.ac.jp', 200, 2, true),
          ('a0000000-0000-4000-8000-000000000005', 'user7@morijyobi.ac.jp',   0, 0, true),
          ('a0000000-0000-4000-8000-000000000005', 'user8@morijyobi.ac.jp',   0, 0, true),

          -- 先週の大会（結果は未公開）
          ('a0000000-0000-4000-8000-000000000006', 'user2@morijyobi.ac.jp', 300, 3, false),
          ('a0000000-0000-4000-8000-000000000006', 'user3@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-000000000006', 'user5@morijyobi.ac.jp', 200, 2, false),
          ('a0000000-0000-4000-8000-000000000006', 'user7@morijyobi.ac.jp', 150, 1, false),
          ('a0000000-0000-4000-8000-000000000006', 'user9@morijyobi.ac.jp',   0, 0, false)
     ) AS v(url, mail, score, number_of_questions, is_published)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (tournament_id, user_id) DO NOTHING;

-- ============================================================
-- 却下・保留のサンプル（request_questions.question_status は not_approved / pending も使える）
-- ============================================================
INSERT INTO questions (name, difficulty, notes, statement, explanation_input, explanation_output, is_draft, is_approved, created_user_id)
SELECT v.name, d.id, v.notes, v.statement, v.explanation_input, v.explanation_output, false, false, u.id
FROM (VALUES
          ('合計金額の計算', '初級', '却下された問題のサンプル',
           '商品の単価 P と個数 Q が与えられます。合計金額を出力してください。',
           '1行目に、半角スペース区切りで整数 P, Q が与えられます。',
           '合計金額を1行で出力してください。'),
          ('連続部分列の最大和', '中級', '保留中の問題のサンプル',
           '長さ N の整数列の連続する部分列のうち、和が最大になるものの和を求めてください。',
           '1行目に整数 N、2行目に半角スペース区切りで N 個の整数が与えられます。',
           '最大の和を1行で出力してください。')
     ) AS v(name, difficulty_name, notes, statement, explanation_input, explanation_output)
         JOIN difficulty d ON d.name = v.difficulty_name
         JOIN users u ON u.mail = 'organizer2@morijyobi.ac.jp'
    ON CONFLICT (name) DO NOTHING;

INSERT INTO testcases (question_id, stdin, expected_output, is_sample, display_order)
SELECT q.id, v.stdin, v.expected_output, v.is_sample, v.display_order
FROM (VALUES
          ('合計金額の計算',     E'100 3\n',           E'300\n', true,  1),
          ('合計金額の計算',     E'0 5\n',             E'0\n',   false, 2),
          ('連続部分列の最大和', E'5\n1 -2 3 4 -1\n',  E'7\n',   true,  1),
          ('連続部分列の最大和', E'3\n-1 -2 -3\n',     E'-1\n',  false, 2)
     ) AS v(question_name, stdin, expected_output, is_sample, display_order)
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, display_order) DO NOTHING;

INSERT INTO requests (description, reviewed_user_id, reviewed_at)
SELECT '【サンプル】承認リクエスト（却下・保留あり）', u.id, current_timestamp - interval '10 days'
FROM users u
WHERE u.mail = 'admin@morijyobi.ac.jp'
  AND NOT EXISTS (SELECT 1 FROM requests WHERE description = '【サンプル】承認リクエスト（却下・保留あり）');

INSERT INTO request_questions (question_id, request_id, question_status, review_reason)
SELECT q.id, r.id, v.question_status, v.review_reason
FROM (VALUES
          ('【サンプル】承認リクエスト（却下・保留あり）', '合計金額の計算',     'not_approved', 'テストケースが不足しています'),
          ('【サンプル】承認リクエスト（却下・保留あり）', '連続部分列の最大和', 'pending',      '制約の見直しが必要なため保留')
     ) AS v(request_description, question_name, question_status, review_reason)
         JOIN requests r ON r.description = v.request_description
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT (question_id, request_id) DO NOTHING;

-- ============================================================
-- 開催中で 2026年12月20日 18:00（日本時間）に終了する大会のサンプル
-- data_additional.sql の後ろに貼り付ける（利用者・問題・模範解答を参照するため）
-- 開始 12/14 18:00 + 制限時間 8640 分（6日間）= 終了 12/20 18:00
-- ============================================================

-- 大会
INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, status, url, is_published)
VALUES
    ('冬のロングラン大会', '2026-12-14 18:00:00+09', '12月20日まで開催中の大会のサンプルです。', 8640, 1440, 'ongoing', 'a0000000-0000-4000-8000-000000000009', true)
    ON CONFLICT (url) DO NOTHING;

-- 出題問題
INSERT INTO question_list (tournament_id, question_id, question_order)
SELECT t.id, q.id, v.question_order
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000009', '回文判定',         1),
          ('a0000000-0000-4000-8000-000000000009', '最大公約数',       2),
          ('a0000000-0000-4000-8000-000000000009', '約数の個数',       3),
          ('a0000000-0000-4000-8000-000000000009', 'ナップサック問題', 4)
     ) AS v(url, question_name, question_order)
         JOIN tournaments t ON t.url = v.url
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT DO NOTHING;

-- エントリー
INSERT INTO entry_users (user_id, tournament_id)
SELECT u.id, t.id
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000009', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000009', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000009', 'user4@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000009', 'user5@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000009', 'user6@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-000000000009', 'user7@morijyobi.ac.jp')
     ) AS v(url, mail)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (user_id, tournament_id) DO NOTHING;

-- 閲覧・提出（opened / submitted は大会開始からの経過分。開始は 12/14 18:00 なので、最大でも約 20 時間後までにしてある）
-- answer が NULL で言語を指定した行は、その言語の模範解答を提出した扱いにする
INSERT INTO users_questions (user_id, question_id, tournament_id, answer, language_id, score, opened_at, submitted_at)
SELECT u.id, q.id, t.id,
       COALESCE(v.answer, (SELECT m.answer FROM model_answers m WHERE m.question_id = q.id AND m.language_id = l.id)),
       l.id, CASE WHEN v.submitted IS NOT NULL THEN v.score END, -- 未提出なら NULL（未計算）
       t.date + v.opened * interval '1 minute',
    t.date + v.submitted * interval '1 minute'
FROM (VALUES
    ('user1@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100,  30,   45),
    ('user1@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100,  50,   80),
    ('user1@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100,  90,  150),
    ('user1@morijyobi.ac.jp', 'ナップサック問題', 'a0000000-0000-4000-8000-000000000009', NULL, NULL,       0, 160, NULL),
    ('user2@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100, 120,  140),
    ('user2@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100, 200,  230),
    ('user2@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-000000000009',
    E'n = int(input())\ncount = 0\nfor i in range(1, n):\n    if n % i == 0:\n        count += 1\nprint(count)', 'Python', 50, 240, 300),
    ('user4@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100, 600,  620),
    ('user4@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-000000000009', NULL, NULL,       0, 650, NULL),
    ('user5@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000009', NULL, 'Python', 100, 700,  730),
    ('user6@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-000000000009', NULL, NULL,       0, 800, NULL)
    ) AS v(mail, question_name, url, answer, language_name, score, opened, submitted)
    JOIN users u ON u.mail = v.mail
    JOIN questions q ON q.name = v.question_name
    JOIN tournaments t ON t.url = v.url
    LEFT JOIN languages l ON l.name = v.language_name
    ON CONFLICT (user_id, question_id, tournament_id) DO NOTHING;

-- テストケースごとの採点結果
-- score に応じて、先頭から順にテストケースを正解（status_id 3）にし、残りを不正解（status_id 4）にする
INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id, stdout, judged_at)
SELECT uq.id, tc.id, gen_random_uuid()::text,
    CASE WHEN tc.display_order * 100 <= uq.score * cnt.total THEN 3 ELSE 4 END,
       CASE WHEN tc.display_order * 100 <= uq.score * cnt.total THEN tc.expected_output ELSE E'0\n' END,
       uq.submitted_at + interval '3 seconds'
FROM users_questions uq
    JOIN tournaments t ON t.id = uq.tournament_id
    JOIN testcases tc ON tc.question_id = uq.question_id
    JOIN (SELECT question_id, count(*) AS total FROM testcases GROUP BY question_id) cnt
    ON cnt.question_id = uq.question_id
WHERE t.url = 'a0000000-0000-4000-8000-000000000009'
  AND uq.submitted_at IS NOT NULL
ON CONFLICT (users_question_id, testcase_id) DO NOTHING;

-- 順位（開催中なので結果は非公開）
INSERT INTO rankings (tournament_id, user_id, score, number_of_questions, is_published)
SELECT t.id, u.id, v.score, v.number_of_questions, v.is_published
FROM (VALUES
          ('a0000000-0000-4000-8000-000000000009', 'user1@morijyobi.ac.jp', 300, 3, false),
          ('a0000000-0000-4000-8000-000000000009', 'user2@morijyobi.ac.jp', 250, 2, false),
          ('a0000000-0000-4000-8000-000000000009', 'user4@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-000000000009', 'user5@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-000000000009', 'user6@morijyobi.ac.jp',   0, 0, false),
          ('a0000000-0000-4000-8000-000000000009', 'user7@morijyobi.ac.jp',   0, 0, false)
     ) AS v(url, mail, score, number_of_questions, is_published)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (tournament_id, user_id) DO NOTHING;

INSERT INTO tournaments (name, date, description, time_limit, stop_remaining_time, status, url, is_published)
VALUES
    ('長時間耐久大会', '2026-12-20 18:00:00+09', '開催中の大会のサンプルです。', 86400, 300, 'ongoing', 'a0000000-0000-4000-8000-100000000009', true)
    ON CONFLICT (url) DO NOTHING;

-- ============================================================
-- 長時間耐久大会（a0000000-0000-4000-8000-100000000009）に紐づくサンプルデータ
-- 先に tournaments の INSERT を流してから、data_additional.sql の後ろに貼り付ける
-- （利用者・問題・模範解答を参照するため）
-- opened / submitted は大会開始（2026-12-20 18:00）からの経過分。最大でも 600 分（12/21 4:00）
-- ============================================================

-- 出題問題
INSERT INTO question_list (tournament_id, question_id, question_order)
SELECT t.id, q.id, v.question_order
FROM (VALUES
          ('a0000000-0000-4000-8000-100000000009', '最大値',           1),
          ('a0000000-0000-4000-8000-100000000009', '回文判定',         2),
          ('a0000000-0000-4000-8000-100000000009', '最大公約数',       3),
          ('a0000000-0000-4000-8000-100000000009', '約数の個数',       4),
          ('a0000000-0000-4000-8000-100000000009', 'ナップサック問題', 5),
          ('a0000000-0000-4000-8000-100000000009', 'Nクイーン',        6)
     ) AS v(url, question_name, question_order)
         JOIN tournaments t ON t.url = v.url
         JOIN questions q ON q.name = v.question_name
    ON CONFLICT DO NOTHING;

-- エントリー
INSERT INTO entry_users (user_id, tournament_id)
SELECT u.id, t.id
FROM (VALUES
          ('a0000000-0000-4000-8000-100000000009', 'user1@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user2@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user4@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user5@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user6@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user7@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user8@morijyobi.ac.jp'),
          ('a0000000-0000-4000-8000-100000000009', 'user9@morijyobi.ac.jp')
     ) AS v(url, mail)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (user_id, tournament_id) DO NOTHING;

-- 閲覧・提出
-- answer が NULL で言語を指定した行は、その言語の模範解答を提出した扱いにする
-- submitted が NULL の行は未提出
INSERT INTO users_questions (user_id, question_id, tournament_id, answer, language_id, score, opened_at, submitted_at)
SELECT u.id, q.id, t.id,
       COALESCE(v.answer, (SELECT m.answer FROM model_answers m WHERE m.question_id = q.id AND m.language_id = l.id)),
       l.id, v.score,
       t.date + v.opened * interval '1 minute',
    t.date + v.submitted * interval '1 minute'
FROM (VALUES
    ('user1@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,   5,  12),
    ('user1@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  15,  30),
    ('user1@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  35,  60),
    ('user1@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  65, 120),
    ('user1@morijyobi.ac.jp', 'ナップサック問題', 'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100, 130, 250),
    ('user1@morijyobi.ac.jp', 'Nクイーン',        'a0000000-0000-4000-8000-100000000009', NULL, NULL,       0, 260, NULL),
    ('user2@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  10,  20),
    ('user2@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  25,  45),
    ('user2@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  50,  90),
    ('user2@morijyobi.ac.jp', '約数の個数',       'a0000000-0000-4000-8000-100000000009',
    E'n = int(input())\ncount = 0\nfor i in range(1, n):\n    if n % i == 0:\n        count += 1\nprint(count)', 'Python', 50, 95, 180),
    ('user4@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  30,  40),
    ('user4@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  45,  70),
    ('user4@morijyobi.ac.jp', '最大公約数',       'a0000000-0000-4000-8000-100000000009',
    E'a, b = map(int, input().split())\nprint(min(a, b))', 'Python', 0, 75, 140),
    ('user5@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100,  60,  80),
    ('user5@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-100000000009',
    E's = input().strip()\nprint(s)', 'Python', 0, 85, 100),
    ('user6@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009', NULL, 'Python', 100, 120, 140),
    ('user6@morijyobi.ac.jp', '回文判定',         'a0000000-0000-4000-8000-100000000009', NULL, NULL,       0, 145, NULL),
    ('user7@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009',
    E'n = int(input())\na = list(map(int, input().split()))\nprint(a[0])', 'Python', 50, 200, 230),
    ('user8@morijyobi.ac.jp', '最大値',           'a0000000-0000-4000-8000-100000000009', NULL, NULL,       0, 300, NULL)
    ) AS v(mail, question_name, url, answer, language_name, score, opened, submitted)
    JOIN users u ON u.mail = v.mail
    JOIN questions q ON q.name = v.question_name
    JOIN tournaments t ON t.url = v.url
    LEFT JOIN languages l ON l.name = v.language_name
    ON CONFLICT (user_id, question_id, tournament_id) DO NOTHING;

-- テストケースごとの採点結果
-- score に応じて、先頭から順にテストケースを正解（status_id 3）にし、残りを不正解（status_id 4）にする
INSERT INTO submission_results (users_question_id, testcase_id, judge0_token, status_id, stdout, judged_at)
SELECT uq.id, tc.id, gen_random_uuid()::text,
    CASE WHEN tc.display_order * 100 <= uq.score * cnt.total THEN 3 ELSE 4 END,
       CASE WHEN tc.display_order * 100 <= uq.score * cnt.total THEN tc.expected_output ELSE E'0\n' END,
       uq.submitted_at + interval '3 seconds'
FROM users_questions uq
    JOIN tournaments t ON t.id = uq.tournament_id
    JOIN testcases tc ON tc.question_id = uq.question_id
    JOIN (SELECT question_id, count(*) AS total FROM testcases GROUP BY question_id) cnt
    ON cnt.question_id = uq.question_id
WHERE t.url = 'a0000000-0000-4000-8000-100000000009'
  AND uq.submitted_at IS NOT NULL
ON CONFLICT (users_question_id, testcase_id) DO NOTHING;

-- 順位（開催中なので結果は非公開）。number_of_questions は満点の問題数
INSERT INTO rankings (tournament_id, user_id, score, number_of_questions, is_published)
SELECT t.id, u.id, v.score, v.number_of_questions, v.is_published
FROM (VALUES
          ('a0000000-0000-4000-8000-100000000009', 'user1@morijyobi.ac.jp', 500, 5, false),
          ('a0000000-0000-4000-8000-100000000009', 'user2@morijyobi.ac.jp', 350, 3, false),
          ('a0000000-0000-4000-8000-100000000009', 'user4@morijyobi.ac.jp', 200, 2, false),
          ('a0000000-0000-4000-8000-100000000009', 'user5@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-100000000009', 'user6@morijyobi.ac.jp', 100, 1, false),
          ('a0000000-0000-4000-8000-100000000009', 'user7@morijyobi.ac.jp',  50, 0, false),
          ('a0000000-0000-4000-8000-100000000009', 'user8@morijyobi.ac.jp',   0, 0, false),
          ('a0000000-0000-4000-8000-100000000009', 'user9@morijyobi.ac.jp',   0, 0, false)
     ) AS v(url, mail, score, number_of_questions, is_published)
         JOIN tournaments t ON t.url = v.url
         JOIN users u ON u.mail = v.mail
    ON CONFLICT (tournament_id, user_id) DO NOTHING;