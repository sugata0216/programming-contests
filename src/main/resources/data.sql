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
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'Java');

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'Python', '3.8.1', 71
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'Python');

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'JavaScript', 'Node.js 12.14.0', 63
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'JavaScript');

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'PHP', '7.4.1', 68
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'PHP');

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'C', 'GCC 9.2.0', 50
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'C');

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'C++', 'GCC 9.2.0', 54
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'C++');

INSERT INTO languages (name, version, judge0_language_id)
SELECT 'C#', 'Mono 6.6.0.161', 51
WHERE NOT EXISTS (SELECT 1 FROM languages WHERE name = 'C#');
