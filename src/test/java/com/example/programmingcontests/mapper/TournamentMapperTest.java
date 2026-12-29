package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.RankingDto;
import com.example.programmingcontests.dto.TournamentHistoryDetailDto;
import com.example.programmingcontests.dto.TournamentQuestionDto;
import com.example.programmingcontests.entity.Tournament;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
// ほかのテーブルが大会を参照しているので、tournaments は消さず、テストごとに固有の url を使う
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class TournamentMapperTest {
    @Autowired
    private TournamentMapper tournamentMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Tournament newTournament(String url, Integer stopRemainingTime) {
        Tournament tournament = new Tournament();
        tournament.setName("春の大会");
        tournament.setDate(OffsetDateTime.parse("2099-04-01T10:00+09:00"));
        tournament.setDescription("概要");
        tournament.setTimeLimit(120);
        tournament.setStopRemainingTime(stopRemainingTime);
        tournament.setUrl(url);
        return tournament;
    }

    @Test
    void 登録すると採番されたidが入り下書きの既定値で保存される() {
        Tournament tournament = newTournament("spring-2099", 30);

        tournamentMapper.insertTournament(tournament);

        assertTrue(tournament.getId() > 0);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM tournaments WHERE id = ?", tournament.getId());
        assertEquals("before", row.get("status"));
        assertEquals(false, row.get("is_published"));
        assertEquals(false, row.get("is_deleted"));
        assertEquals(120, row.get("time_limit"));
        assertEquals(30, row.get("stop_remaining_time"));
        assertEquals("spring-2099", row.get("url"));
        assertNotNull(row.get("created_at"));
    }

    @Test
    void 更新停止がnullならNULLで保存される() {
        Tournament tournament = newTournament("null-stop-2099", null);

        tournamentMapper.insertTournament(tournament);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tournaments WHERE id = ? AND stop_remaining_time IS NULL", Integer.class, tournament.getId());
        assertEquals(1, count);
    }

    @Test
    void URLが使われていればtrueを返す() {
        tournamentMapper.insertTournament(newTournament("used-url-2099", 30));

        assertTrue(tournamentMapper.existsTournamentByUrl("used-url-2099"));
        assertFalse(tournamentMapper.existsTournamentByUrl("unused-url-2099"));
    }

    @Test
    void 論理削除済みの大会のURLもtrueを返す() {
        jdbcTemplate.update("INSERT INTO tournaments (name, date, description, time_limit, url, is_deleted)"
                + " VALUES ('削除済み', now(), '', 60, 'deleted-url-2099', true)");

        assertTrue(tournamentMapper.existsTournamentByUrl("deleted-url-2099"));
    }

    @Test
    void 出題する問題を順番付きで登録できる() {
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer)"
                + " VALUES ('question-list-owner@example.com', 'owner', 'x', true)");
        int userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE mail = 'question-list-owner@example.com'", Integer.class);
        int difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty ORDER BY id LIMIT 1", Integer.class);
        jdbcTemplate.update("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id) VALUES ('出題テスト用の問題', ?, 's', 'i', 'o', false, true, ?)",
                difficultyId, userId);
        int questionId = jdbcTemplate.queryForObject(
                "SELECT id FROM questions WHERE name = '出題テスト用の問題'", Integer.class);
        Tournament tournament = newTournament("question-list-2099", null);
        tournamentMapper.insertTournament(tournament);

        tournamentMapper.insertQuestionList(tournament.getId(), questionId, 1);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT question_id, question_order FROM question_list WHERE tournament_id = ?", tournament.getId());
        assertEquals(questionId, row.get("question_id"));
        assertEquals(1, row.get("question_order"));
    }

    // 出題テスト用の問題を1件登録し、id を返す。作成者のユーザーも mail を変えて作る
    private int insertQuestion(String name) {
        String mail = name + "-owner@example.com";
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES (?, 'owner', 'x', true)", mail);
        int userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = ?", Integer.class, mail);
        int difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty ORDER BY id LIMIT 1", Integer.class);
        jdbcTemplate.update("INSERT INTO questions (name, difficulty, statement, explanation_input, explanation_output,"
                + " is_draft, is_approved, created_user_id) VALUES (?, ?, 's', 'i', 'o', false, true, ?)",
                name, difficultyId, userId);
        return jdbcTemplate.queryForObject("SELECT id FROM questions WHERE name = ?", Integer.class, name);
    }

    @Test
    void 一覧は削除済みを除き開始日時の新しい順に返す() {
        Tournament april = newTournament("list-april-2099", null);
        tournamentMapper.insertTournament(april);
        Tournament may = newTournament("list-may-2099", null);
        may.setDate(OffsetDateTime.parse("2099-05-01T10:00+09:00"));
        tournamentMapper.insertTournament(may);
        Tournament deleted = newTournament("list-deleted-2099", null);
        tournamentMapper.insertTournament(deleted);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", deleted.getId());

        List<Integer> ids = tournamentMapper.selectAllForAdmin().stream().map(Tournament::getId).toList();

        assertTrue(ids.contains(april.getId()));
        assertTrue(ids.indexOf(may.getId()) < ids.indexOf(april.getId()));
        assertFalse(ids.contains(deleted.getId()));
    }

    @Test
    void idで取得できる() {
        Tournament tournament = newTournament("select-by-id-2099", 30);
        tournamentMapper.insertTournament(tournament);

        Tournament found = tournamentMapper.selectTournamentById(tournament.getId());

        assertEquals("春の大会", found.getName());
        assertEquals("select-by-id-2099", found.getUrl());
        assertEquals(120, found.getTimeLimit());
        assertEquals(30, found.getStopRemainingTime());
        assertEquals("before", found.getStatus());
        assertEquals(false, found.getIsPublished());
        assertTrue(OffsetDateTime.parse("2099-04-01T10:00+09:00").isEqual(found.getDate()));
    }

    @Test
    void 削除済みや存在しないidはnull() {
        Tournament tournament = newTournament("select-deleted-2099", null);
        tournamentMapper.insertTournament(tournament);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", tournament.getId());

        assertNull(tournamentMapper.selectTournamentById(tournament.getId()));
        assertNull(tournamentMapper.selectTournamentById(-1));
    }

    @Test
    void 出題問題のidを出題順に返す() {
        int a = insertQuestion("出題順テストA");
        int b = insertQuestion("出題順テストB");
        Tournament tournament = newTournament("question-order-2099", null);
        tournamentMapper.insertTournament(tournament);
        tournamentMapper.insertQuestionList(tournament.getId(), a, 2);
        tournamentMapper.insertQuestionList(tournament.getId(), b, 1);

        assertEquals(List.of(b, a), tournamentMapper.selectQuestionIdsByTournamentId(tournament.getId()));
    }

    @Test
    void 下書きなら更新して1を返しupdated_atが入る() {
        Tournament tournament = newTournament("update-draft-2099", 30);
        tournamentMapper.insertTournament(tournament);
        tournament.setName("夏の大会");
        tournament.setDate(OffsetDateTime.parse("2099-07-01T13:00+09:00"));
        tournament.setDescription("新しい概要");
        tournament.setTimeLimit(90);
        tournament.setStopRemainingTime(null);
        tournament.setUrl("update-draft-new-2099");

        int updated = tournamentMapper.updateDraftTournament(tournament);

        assertEquals(1, updated);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM tournaments WHERE id = ?", tournament.getId());
        assertEquals("夏の大会", row.get("name"));
        assertEquals("新しい概要", row.get("description"));
        assertEquals(90, row.get("time_limit"));
        assertNull(row.get("stop_remaining_time"));
        assertEquals("update-draft-new-2099", row.get("url"));
        assertNotNull(row.get("updated_at"));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tournaments WHERE id = ?"
                + " AND date = '2099-07-01T13:00+09:00'::timestamptz", Integer.class, tournament.getId()));
    }

    @Test
    void 公開済みや開催中なら更新せず0を返す() {
        Tournament published = newTournament("update-published-2099", null);
        tournamentMapper.insertTournament(published);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true WHERE id = ?", published.getId());
        Tournament ongoing = newTournament("update-ongoing-2099", null);
        tournamentMapper.insertTournament(ongoing);
        jdbcTemplate.update("UPDATE tournaments SET status = 'ongoing' WHERE id = ?", ongoing.getId());
        published.setName("変えた名前");
        ongoing.setName("変えた名前");

        assertEquals(0, tournamentMapper.updateDraftTournament(published));
        assertEquals(0, tournamentMapper.updateDraftTournament(ongoing));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tournaments WHERE id IN (?, ?)"
                + " AND name = '変えた名前'", Integer.class, published.getId(), ongoing.getId()));
    }

    @Test
    void 公開済みで開催前の大会を開始すると開催中になり開始日時が今になる() {
        Tournament tournament = newTournament("start-published-2099", null);
        tournamentMapper.insertTournament(tournament);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true WHERE id = ?", tournament.getId());

        assertEquals(1, tournamentMapper.startPublishedTournament(tournament.getId()));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT status, date = current_timestamp AS date_is_now FROM tournaments WHERE id = ?",
                tournament.getId());
        assertEquals("ongoing", row.get("status"));
        // 同じトランザクションの中なので、current_timestamp は UPDATE のときと同じ値になる
        assertEquals(true, row.get("date_is_now"));
    }

    @Test
    void 下書きや削除済みや開催中の大会は開始せず0を返す() {
        Tournament draft = newTournament("start-draft-2099", null);
        tournamentMapper.insertTournament(draft);
        Tournament deleted = newTournament("start-deleted-2099", null);
        tournamentMapper.insertTournament(deleted);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true, is_deleted = true WHERE id = ?", deleted.getId());
        Tournament ongoing = newTournament("start-ongoing-2099", null);
        tournamentMapper.insertTournament(ongoing);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true, status = 'ongoing' WHERE id = ?", ongoing.getId());

        assertEquals(0, tournamentMapper.startPublishedTournament(draft.getId()));
        assertEquals(0, tournamentMapper.startPublishedTournament(deleted.getId()));
        assertEquals(0, tournamentMapper.startPublishedTournament(ongoing.getId()));
        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tournaments WHERE id IN (?, ?)"
                + " AND status = 'before' AND date = '2099-04-01T10:00+09:00'::timestamptz",
                Integer.class, draft.getId(), deleted.getId()));
    }

    // 制限時間 120 分の大会を、今から minutesAgo 分前に始まったことにして作り、id を返す
    private int insertStartedTournament(String url, String status, int minutesAgo) {
        Tournament tournament = newTournament(url, null);
        tournamentMapper.insertTournament(tournament);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true, status = ?,"
                + " date = current_timestamp - make_interval(mins => ?) WHERE id = ?", status, minutesAgo, tournament.getId());
        return tournament.getId();
    }

    private String statusOf(int id) {
        return jdbcTemplate.queryForObject("SELECT status FROM tournaments WHERE id = ?", String.class, id);
    }

    @Test
    void 制限時間を過ぎた開催中の大会は終了になる() {
        int expired = insertStartedTournament("finish-expired-2099", "ongoing", 121);
        // 同じトランザクションの中では current_timestamp が変わらないので、ちょうど制限時間になる
        int justExpired = insertStartedTournament("finish-just-2099", "ongoing", 120);

        tournamentMapper.finishExpiredTournaments();

        assertEquals("after", statusOf(expired));
        assertEquals("after", statusOf(justExpired));
        assertNotNull(jdbcTemplate.queryForMap("SELECT updated_at FROM tournaments WHERE id = ?", expired).get("updated_at"));
    }

    @Test
    void 制限時間内や開催前や削除済みの大会は終了にしない() {
        int running = insertStartedTournament("finish-running-2099", "ongoing", 119);
        int before = insertStartedTournament("finish-before-2099", "before", 121);
        int deleted = insertStartedTournament("finish-deleted-2099", "ongoing", 121);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", deleted);

        tournamentMapper.finishExpiredTournaments();

        assertEquals("ongoing", statusOf(running));
        assertEquals("before", statusOf(before));
        assertEquals("ongoing", statusOf(deleted));
    }

    @Test
    void 出題問題をまとめて消せる() {
        int a = insertQuestion("削除テストA");
        int b = insertQuestion("削除テストB");
        Tournament tournament = newTournament("delete-question-list-2099", null);
        tournamentMapper.insertTournament(tournament);
        tournamentMapper.insertQuestionList(tournament.getId(), a, 1);
        tournamentMapper.insertQuestionList(tournament.getId(), b, 2);

        tournamentMapper.deleteQuestionList(tournament.getId());

        assertTrue(tournamentMapper.selectQuestionIdsByTournamentId(tournament.getId()).isEmpty());
    }

    // 終了した公開済みの大会を作り、id を返す
    private int insertFinishedTournament(String url) {
        Tournament tournament = newTournament(url, null);
        tournamentMapper.insertTournament(tournament);
        jdbcTemplate.update("UPDATE tournaments SET status = 'after', is_published = true WHERE id = ?", tournament.getId());
        return tournament.getId();
    }

    // ユーザーを作り、id を返す
    private int insertUser(String mail, String name) {
        jdbcTemplate.update("INSERT INTO users (mail, name, password) VALUES (?, ?, 'x')", mail, name);
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = ?", Integer.class, mail);
    }

    @Test
    void 詳細は終了した公開済みの大会だけを返す() {
        int id = insertFinishedTournament("history-detail-2099");
        int taro = insertUser("history-detail-taro@example.com", "太郎");
        int hanako = insertUser("history-detail-hanako@example.com", "花子");
        jdbcTemplate.update("INSERT INTO entry_users (user_id, tournament_id) VALUES (?, ?), (?, ?)", taro, id, hanako, id);
        jdbcTemplate.update("INSERT INTO rankings (tournament_id, user_id, score, number_of_questions, is_published)"
                + " VALUES (?, ?, 100, 1, true)", id, taro);
        Tournament draft = newTournament("history-detail-draft-2099", null);
        tournamentMapper.insertTournament(draft);
        int deleted = insertFinishedTournament("history-detail-deleted-2099");
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", deleted);
        int ongoing = insertFinishedTournament("history-detail-ongoing-2099");
        jdbcTemplate.update("UPDATE tournaments SET status = 'ongoing' WHERE id = ?", ongoing);

        TournamentHistoryDetailDto detail = tournamentMapper.selectHistoryDetail("history-detail-2099");

        assertEquals(id, detail.getId());
        assertEquals("春の大会", detail.getName());
        assertEquals(OffsetDateTime.parse("2099-04-01T10:00+09:00").toInstant(), detail.getStartAt().toInstant());
        assertEquals(120, detail.getTimeLimit());
        assertEquals(2, detail.getParticipantCount());
        assertTrue(detail.isResultPublished());
        assertNull(tournamentMapper.selectHistoryDetail("history-detail-draft-2099"));
        assertNull(tournamentMapper.selectHistoryDetail("history-detail-deleted-2099"));
        assertNull(tournamentMapper.selectHistoryDetail("history-detail-ongoing-2099"));
        assertNull(tournamentMapper.selectHistoryDetail("history-detail-none-2099"));
    }

    @Test
    void 順位が公開されていなければ未公開として返す() {
        int id = insertFinishedTournament("history-unpublished-2099");
        int taro = insertUser("history-unpublished-taro@example.com", "太郎");
        jdbcTemplate.update("INSERT INTO rankings (tournament_id, user_id, score, number_of_questions)"
                + " VALUES (?, ?, 100, 1)", id, taro);

        TournamentHistoryDetailDto detail = tournamentMapper.selectHistoryDetail("history-unpublished-2099");

        assertFalse(detail.isResultPublished());
        assertEquals(0, detail.getParticipantCount());
    }

    @Test
    void 順位は同点を同じ順位にし10位以内をすべて返す() {
        int id = insertFinishedTournament("history-ranking-2099");
        // 11人。10位が2人（名前は い と あ）で、未公開の行も含む
        int[] scores = {900, 800, 800, 700, 600, 500, 400, 300, 200, 100, 100, 50};
        String[] names = {"a", "c", "b", "d", "e", "f", "g", "h", "i", "い", "あ", "z"};
        for (int i = 0; i < scores.length; i++) {
            int userId = insertUser("history-ranking-" + i + "@example.com", names[i]);
            jdbcTemplate.update("INSERT INTO rankings (tournament_id, user_id, score, number_of_questions)"
                    + " VALUES (?, ?, ?, 1)", id, userId, scores[i]);
        }

        List<RankingDto> rankings = tournamentMapper.selectTopRankings(id);

        assertEquals(List.of(1, 2, 2, 4, 5, 6, 7, 8, 9, 10, 10),
                rankings.stream().map(RankingDto::getRank).toList());
        assertEquals(List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "あ", "い"),
                rankings.stream().map(RankingDto::getUserName).toList());
        assertEquals(new BigDecimal("900.0"), rankings.get(0).getScore());
        assertEquals(new BigDecimal("100.0"), rankings.get(10).getScore());
    }

    @Test
    void 出題した問題を出題順に難易度名付きで返す() {
        int id = insertFinishedTournament("history-questions-2099");
        int first = insertQuestion("履歴の問題1");
        int second = insertQuestion("履歴の問題2");
        tournamentMapper.insertQuestionList(id, second, 1);
        tournamentMapper.insertQuestionList(id, first, 2);
        String difficulty = jdbcTemplate.queryForObject("SELECT name FROM difficulty ORDER BY id LIMIT 1", String.class);

        List<TournamentQuestionDto> questions = tournamentMapper.selectTournamentQuestions(id);

        assertEquals(List.of("履歴の問題2", "履歴の問題1"), questions.stream().map(TournamentQuestionDto::getName).toList());
        assertEquals(List.of(1, 2), questions.stream().map(TournamentQuestionDto::getQuestionOrder).toList());
        assertEquals(difficulty, questions.get(0).getDifficultyName());
    }

    @Test
    void 出題した問題のidと承認と削除の状態を返す() {
        int id = insertFinishedTournament("history-question-state-2099");
        int approved = insertQuestion("状態の問題1");
        int unapproved = insertQuestion("状態の問題2");
        int deleted = insertQuestion("状態の問題3");
        jdbcTemplate.update("UPDATE questions SET is_approved = false WHERE id = ?", unapproved);
        jdbcTemplate.update("UPDATE questions SET is_deleted = true WHERE id = ?", deleted);
        tournamentMapper.insertQuestionList(id, approved, 1);
        tournamentMapper.insertQuestionList(id, unapproved, 2);
        tournamentMapper.insertQuestionList(id, deleted, 3);

        List<TournamentQuestionDto> questions = tournamentMapper.selectTournamentQuestions(id);

        assertEquals(List.of(approved, unapproved, deleted), questions.stream().map(TournamentQuestionDto::getId).toList());
        assertEquals(List.of(true, false, true), questions.stream().map(TournamentQuestionDto::isApproved).toList());
        assertEquals(List.of(false, false, true), questions.stream().map(TournamentQuestionDto::isDeleted).toList());
    }

    @Test
    void FOR_UPDATEで読むと大会を返し削除済みならnull() {
        Tournament tournament = newTournament("for-update-2099", null);
        tournamentMapper.insertTournament(tournament);
        Tournament deleted = newTournament("for-update-deleted-2099", null);
        tournamentMapper.insertTournament(deleted);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", deleted.getId());

        assertEquals("for-update-2099", tournamentMapper.selectTournamentByIdForUpdate(tournament.getId()).getUrl());
        assertNull(tournamentMapper.selectTournamentByIdForUpdate(deleted.getId()));
    }

    // 問題を1問出題する大会を作り、大会の id を返す
    private int tournamentWithQuestion(String url, int questionId) {
        Tournament tournament = newTournament(url, null);
        tournamentMapper.insertTournament(tournament);
        tournamentMapper.insertQuestionList(tournament.getId(), questionId, 1);
        return tournament.getId();
    }

    @Test
    void 出題する問題がどれも承認済みで削除されていなければfalse() {
        int id = tournamentWithQuestion("usable-question-2099", insertQuestion("公開確認の問題OK"));

        assertFalse(tournamentMapper.existsUnusableQuestion(id));
    }

    @Test
    void 出題する問題に未承認の問題があればtrue() {
        int questionId = insertQuestion("公開確認の問題未承認");
        int id = tournamentWithQuestion("unapproved-question-2099", questionId);
        jdbcTemplate.update("UPDATE questions SET is_approved = false WHERE id = ?", questionId);

        assertTrue(tournamentMapper.existsUnusableQuestion(id));
    }

    @Test
    void 出題する問題に削除済みの問題があればtrue() {
        int questionId = insertQuestion("公開確認の問題削除済み");
        int id = tournamentWithQuestion("deleted-question-2099", questionId);
        jdbcTemplate.update("UPDATE questions SET is_deleted = true WHERE id = ?", questionId);

        assertTrue(tournamentMapper.existsUnusableQuestion(id));
    }

    @Test
    void 下書きなら公開して1を返しupdated_atが入る() {
        Tournament tournament = newTournament("publish-draft-2099", null);
        tournamentMapper.insertTournament(tournament);

        assertEquals(1, tournamentMapper.publishDraftTournament(tournament.getId()));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM tournaments WHERE id = ?", tournament.getId());
        assertEquals(true, row.get("is_published"));
        assertNotNull(row.get("updated_at"));
    }

    @Test
    void 公開済みや開催中や削除済みなら公開せず0を返す() {
        Tournament published = newTournament("publish-published-2099", null);
        tournamentMapper.insertTournament(published);
        jdbcTemplate.update("UPDATE tournaments SET is_published = true WHERE id = ?", published.getId());
        Tournament ongoing = newTournament("publish-ongoing-2099", null);
        tournamentMapper.insertTournament(ongoing);
        jdbcTemplate.update("UPDATE tournaments SET status = 'ongoing' WHERE id = ?", ongoing.getId());
        Tournament deleted = newTournament("publish-deleted-2099", null);
        tournamentMapper.insertTournament(deleted);
        jdbcTemplate.update("UPDATE tournaments SET is_deleted = true WHERE id = ?", deleted.getId());

        assertEquals(0, tournamentMapper.publishDraftTournament(published.getId()));
        assertEquals(0, tournamentMapper.publishDraftTournament(ongoing.getId()));
        assertEquals(0, tournamentMapper.publishDraftTournament(deleted.getId()));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tournaments WHERE id = ? AND is_published = true",
                Integer.class, ongoing.getId()));
    }
}
