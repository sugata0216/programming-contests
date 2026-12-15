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
       l.id, v.score,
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