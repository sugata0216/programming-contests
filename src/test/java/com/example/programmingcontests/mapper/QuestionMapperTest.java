package com.example.programmingcontests.mapper;

import com.example.programmingcontests.dto.QuestionListItemDto;
import com.example.programmingcontests.dto.QuestionTournamentDto;
import com.example.programmingcontests.entity.Question;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// PG* の環境変数で指定した PostgreSQL に対して実行する。各テストはロールバックされる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuestionMapperTest {
    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int difficultyId;
    private int ownerId;
    private int otherId;

    @BeforeEach
    void setUp() {
        // data.sql のサンプルデータが子のテーブルから参照しているので、参照している行ごと空にする。
        // TRUNCATE もテストの終わりにロールバックされる
        jdbcTemplate.update("TRUNCATE request_questions, requests, question_list, questions, users, difficulty CASCADE");
        jdbcTemplate.update("INSERT INTO difficulty (name, estimated_duration) VALUES ('easy', 10)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('owner@example.com', 'owner', 'x', true)");
        jdbcTemplate.update("INSERT INTO users (mail, name, password, is_organizer) VALUES ('other@example.com', 'other', 'x', true)");
        difficultyId = jdbcTemplate.queryForObject("SELECT id FROM difficulty", Integer.class);
        ownerId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = 'owner@example.com'", Integer.class);
        otherId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE mail = 'other@example.com'", Integer.class);

        // 名前, is_draft, is_approved, is_deleted, 作成者（この順に id が振られる）
        insert("approved", false, true, false, ownerId);
        insert("approved-other", false, true, false, otherId);
        insert("approved-draft", true, true, false, ownerId); // フラグの組み合わせがおかしいが、承認済みとして扱う
        insert("approved-deleted", false, true, true, ownerId);
        insert("draft-owner", true, false, false, ownerId);
        insert("draft-other", true, false, false, otherId);
        insert("draft-deleted", true, false, true, ownerId);
        insert("requested-owner", false, false, false, ownerId);
        insert("requested-other", false, false, false, otherId);
        insert("requested-deleted", false, false, true, ownerId);
    }

    private void insert(String name, boolean isDraft, boolean isApproved, boolean isDeleted, int createdUserId) {
        jdbcTemplate.update(
                "INSERT INTO questions (name, difficulty, notes, statement, explanation_input, explanation_output, is_draft, is_approved, created_user_id, is_deleted)"
                        + " VALUES (?, ?, 'memo', 's', 'i', 'o', ?, ?, ?, ?)",
                name, difficultyId, isDraft, isApproved, createdUserId, isDeleted);
    }

    private int idOf(String name) {
        return jdbcTemplate.queryForObject("SELECT id FROM questions WHERE name = ?", Integer.class, name);
    }

    private boolean isDeleted(String name) {
        return jdbcTemplate.queryForObject("SELECT is_deleted FROM questions WHERE name = ?", Boolean.class, name);
    }

    // 大会を作り、問題を出題に入れる。url は大会ごとに変える
    private void addToTournament(String questionName, String status, boolean tournamentDeleted) {
        String url = "del-" + UUID.randomUUID().toString().substring(0, 8);
        int tournamentId = jdbcTemplate.queryForObject(
                "INSERT INTO tournaments (name, date, description, time_limit, status, url, is_deleted)"
                        + " VALUES ('t', current_timestamp, 'd', 60, ?, ?, ?) RETURNING id",
                Integer.class, status, url, tournamentDeleted);
        int questionId = idOf(questionName);
        jdbcTemplate.update("INSERT INTO question_list (tournament_id, question_id, question_order) VALUES (?, ?, 1)",
                tournamentId, questionId);
    }

    // リクエストを1件作り、問題を指定の審査状態で入れる。sent が true なら結果を送信済み（reviewed_at あり）
    private void addToRequest(String questionName, String questionStatus, boolean sent) {
        int requestId = jdbcTemplate.queryForObject(
                "INSERT INTO requests (description, reviewed_at) VALUES ('d', "
                        + (sent ? "current_timestamp" : "NULL") + ") RETURNING id", Integer.class);
        jdbcTemplate.update("INSERT INTO request_questions (question_id, request_id, question_status) VALUES (?, ?, ?)",
                idOf(questionName), requestId, questionStatus);
    }

    private List<String> names(List<Question> questions) {
        return questions.stream().map(Question::getName).toList();
    }

    @Test
    void 承認済みは削除されていない承認済みの問題を作成者を問わずid順で返す() {
        assertEquals(List.of("approved", "approved-other", "approved-draft"), names(questionMapper.getApprovedQuestions()));
    }

    @Test
    void 承認済みの取得では各フィールドを取り問題文と説明は取らない() {
        Question question = questionMapper.getApprovedQuestions().get(0);

        assertEquals("approved", question.getName());
        assertEquals(difficultyId, question.getDifficulty());
        assertEquals("memo", question.getNotes());
        assertFalse(question.isDraft());
        assertTrue(question.isApproved());
        assertNotNull(question.getCreatedAt());
        assertEquals(ownerId, question.getCreatedUserId());
        assertNull(question.getUpdatedAt());
        assertNull(question.getUpdatedUserId());
        assertFalse(question.isDeleted());
        assertNull(question.getStatement());
        assertNull(question.getExplanationInput());
        assertNull(question.getExplanationOutput());
    }

    private List<String> itemNames(List<QuestionListItemDto> items) {
        return items.stream().map(QuestionListItemDto::getName).toList();
    }

    @Test
    void 一覧の仮保存は全員分をid順で返し承認済みは含まない() {
        assertEquals(List.of("draft-owner", "draft-other"), itemNames(questionMapper.getDraftListItems(null)));
    }

    @Test
    void 一覧の仮保存を作成者で絞り込む() {
        assertEquals(List.of("draft-owner"), itemNames(questionMapper.getDraftListItems(ownerId)));
        assertEquals(List.of("draft-other"), itemNames(questionMapper.getDraftListItems(otherId)));
    }

    @Test
    void 一覧のリクエスト済みは全員分をid順で返す() {
        assertEquals(List.of("requested-owner", "requested-other"), itemNames(questionMapper.getRequestedListItems(null)));
    }

    @Test
    void 一覧のリクエスト済みを作成者で絞り込む() {
        assertEquals(List.of("requested-owner"), itemNames(questionMapper.getRequestedListItems(ownerId)));
        assertEquals(List.of("requested-other"), itemNames(questionMapper.getRequestedListItems(otherId)));
    }

    @Test
    void いない作成者で絞ると空のリストを返す() {
        assertTrue(questionMapper.getDraftListItems(-1).isEmpty());
        assertTrue(questionMapper.getRequestedListItems(-1).isEmpty());
    }

    @Test
    void 一覧のリクエスト済みには最新のリクエストの判断だけが入る() {
        addToRequest("requested-owner", "not_approved", true);
        jdbcTemplate.update("UPDATE requests SET created_at = created_at - interval '1 day'");
        jdbcTemplate.update("UPDATE request_questions SET review_reason = '前回の理由'");
        addToRequest("requested-owner", "not_reviewed", false);
        addToRequest("requested-other", "not_approved", true);
        jdbcTemplate.update("UPDATE request_questions SET review_reason = '直してください' WHERE question_id = ?",
                idOf("requested-other"));

        List<QuestionListItemDto> items = questionMapper.getRequestedListItems(null);

        assertEquals(List.of("requested-owner", "requested-other"), itemNames(items));
        assertEquals(jdbcTemplate.queryForObject("SELECT max(request_id) FROM request_questions WHERE question_id = ?",
                Integer.class, idOf("requested-owner")), items.get(0).getRequestId());
        assertEquals("d", items.get(0).getRequestDescription());
        assertNotNull(items.get(0).getRequestedAt());
        assertEquals("not_reviewed", items.get(0).getQuestionStatus());
        assertNull(items.get(0).getReviewReason());
        assertNull(items.get(0).getReviewedAt());
        assertEquals("not_approved", items.get(1).getQuestionStatus());
        assertEquals("直してください", items.get(1).getReviewReason());
        assertNotNull(items.get(1).getReviewedAt());
    }

    @Test
    void 一覧のリクエスト済みは未送信のリクエストを古い順に並べ送信済みと記録なしを後にする() {
        insert("unsent-new", false, false, false, ownerId);
        insert("unsent-old-1", false, false, false, ownerId);
        insert("unsent-old-2", false, false, false, otherId);
        addToRequest("requested-other", "not_approved", true);
        addToRequest("unsent-new", "approved", false);
        addToRequest("unsent-old-2", "not_reviewed", false);
        jdbcTemplate.update("UPDATE requests SET created_at = created_at - interval '1 day'"
                + " WHERE id = (SELECT request_id FROM request_questions WHERE question_id = ?)", idOf("unsent-old-2"));
        jdbcTemplate.update("INSERT INTO request_questions (question_id, request_id, question_status)"
                + " SELECT ?, request_id, 'approved' FROM request_questions WHERE question_id = ?",
                idOf("unsent-old-1"), idOf("unsent-old-2"));

        List<QuestionListItemDto> items = questionMapper.getRequestedListItems(null);

        assertEquals(List.of("unsent-old-1", "unsent-old-2", "unsent-new", "requested-other", "requested-owner"),
                itemNames(items));
        assertEquals(items.get(0).getRequestId(), items.get(1).getRequestId());
        assertNull(items.get(4).getRequestId());
    }

    @Test
    void 一覧の承認済みは条件がなければ全部を難易度の名前つきで返す() {
        List<QuestionListItemDto> items = questionMapper.getApprovedListItems("", null);

        assertEquals(List.of("approved", "approved-other", "approved-draft"), itemNames(items));
        assertEquals(idOf("approved"), items.get(0).getId());
        assertEquals("easy", items.get(0).getDifficultyName());
        assertEquals("s", items.get(0).getStatementSummary());
    }

    @Test
    void 一覧の承認済みと仮保存には作成者と開催中か終了した大会で出題したかが入る() {
        addToTournament("approved", "before", false);
        addToTournament("approved-other", "ongoing", false);
        addToTournament("approved-draft", "after", true);
        addToTournament("draft-other", "after", false);

        List<QuestionListItemDto> approved = questionMapper.getApprovedListItems("", null);
        List<QuestionListItemDto> drafts = questionMapper.getDraftListItems(null);

        assertEquals(List.of(ownerId, otherId, ownerId), approved.stream().map(QuestionListItemDto::getCreatedUserId).toList());
        assertEquals(List.of(false, true, true), approved.stream().map(QuestionListItemDto::isInStartedTournament).toList());
        assertEquals(List.of(ownerId, otherId), drafts.stream().map(QuestionListItemDto::getCreatedUserId).toList());
        assertEquals(List.of(false, true), drafts.stream().map(QuestionListItemDto::isInStartedTournament).toList());
    }

    @Test
    void 一覧の3つのタブに管理用の名称と作成者の名前が入る() {
        jdbcTemplate.update("UPDATE questions SET management_name = '管理-' || name WHERE created_user_id = ?", ownerId);

        for (List<QuestionListItemDto> items : List.of(questionMapper.getApprovedListItems("", null),
                questionMapper.getDraftListItems(null), questionMapper.getRequestedListItems(null))) {
            // どのタブも、1件目は owner、2件目は other の問題
            assertEquals("管理-" + items.get(0).getName(), items.get(0).getManagementName());
            assertEquals("owner", items.get(0).getCreatedUserName());
            assertNull(items.get(1).getManagementName());
            assertEquals("other", items.get(1).getCreatedUserName());
        }
    }

    private int insertTournament(String name, String status, boolean published, boolean deleted, int daysAgo) {
        int id = jdbcTemplate.queryForObject(
                "INSERT INTO tournaments (name, date, description, time_limit, status, url, is_published, is_deleted)"
                        + " VALUES (?, current_timestamp - make_interval(days => ?), 'd', 60, ?, ?, ?, ?) RETURNING id",
                Integer.class, name, daysAgo, status, UUID.randomUUID().toString(), published, deleted);
        jdbcTemplate.update("INSERT INTO question_list (tournament_id, question_id, question_order) VALUES (?, ?, 1)",
                id, idOf("approved"));
        return id;
    }

    @Test
    void 問題を使う大会は削除済みを除き開催日時の新しい順に返す() {
        int oldId = insertTournament("古い", "after", true, false, 10);
        int draftId = insertTournament("下書き", "before", false, false, -10);
        insertTournament("削除済み", "before", false, true, 0);
        int ongoingId = insertTournament("開催中", "ongoing", true, false, 0);

        List<QuestionTournamentDto> items = questionMapper.getQuestionTournaments();

        assertEquals(List.of(draftId, ongoingId, oldId), items.stream().map(QuestionTournamentDto::getTournamentId).toList());
        assertEquals(List.of("下書き", "開催中", "古い"), items.stream().map(QuestionTournamentDto::getTournamentName).toList());
        assertEquals(List.of("before", "ongoing", "after"), items.stream().map(QuestionTournamentDto::getStatus).toList());
        assertEquals(List.of(false, true, true), items.stream().map(QuestionTournamentDto::isPublished).toList());
        assertEquals(idOf("approved"), items.get(0).getQuestionId());
    }

    @Test
    void 一覧の承認済みを問題名の一部と難易度で絞り込む() {
        int hardId = jdbcTemplate.queryForObject(
                "INSERT INTO difficulty (name, estimated_duration) VALUES ('hard', 60) RETURNING id", Integer.class);
        jdbcTemplate.update("UPDATE questions SET difficulty = ? WHERE name = 'approved-draft'", hardId);

        assertEquals(List.of("approved-other"), itemNames(questionMapper.getApprovedListItems("OTHER", null)));
        assertEquals(List.of("approved-draft"), itemNames(questionMapper.getApprovedListItems("", hardId)));
        assertTrue(questionMapper.getApprovedListItems("other", hardId).isEmpty());
        assertTrue(questionMapper.getApprovedListItems("%", null).isEmpty());
        assertTrue(questionMapper.getApprovedListItems("_", null).isEmpty());
    }

    @Test
    void 一覧の問題文は60文字までにする() {
        jdbcTemplate.update("UPDATE questions SET statement = repeat('あ', 60) WHERE name = 'approved'");
        jdbcTemplate.update("UPDATE questions SET statement = repeat('あ', 61) WHERE name = 'approved-other'");

        List<QuestionListItemDto> items = questionMapper.getApprovedListItems("", null);

        assertEquals("あ".repeat(60), items.get(0).getStatementSummary());
        assertEquals("あ".repeat(60) + "…", items.get(1).getStatementSummary());
    }

    @Test
    void insertQuestion_setsGeneratedId() {
        Question q = new Question();
        q.setName("new-question"); q.setDifficulty(difficultyId); q.setStatement("s");
        q.setExplanationInput("i"); q.setExplanationOutput("o"); q.setCreatedUserId(ownerId);
        questionMapper.insertQuestion(q);
        assertTrue(q.getId() > 0);
        assertNull(questionMapper.getQuestionById(q.getId()).getManagementName());
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT is_draft, is_approved FROM questions WHERE id = ?", q.getId());
        assertEquals(true, row.get("is_draft"));
        assertEquals(false, row.get("is_approved"));
    }

    @Test
    void 管理用の名称を登録し更新で変えられる() {
        Question q = new Question();
        q.setName("new-question"); q.setDifficulty(difficultyId); q.setStatement("s");
        q.setExplanationInput("i"); q.setExplanationOutput("o"); q.setCreatedUserId(ownerId);
        q.setManagementName("2027年夏作成");
        questionMapper.insertQuestion(q);
        assertEquals("2027年夏作成", questionMapper.getQuestionById(q.getId()).getManagementName());

        q.setUpdatedUserId(ownerId);
        q.setManagementName(null);
        assertEquals(1, questionMapper.updateQuestion(q, false));
        assertNull(questionMapper.getQuestionById(q.getId()).getManagementName());
    }

    @Test
    void existsQuestionByName_includesDeleted() {
        assertTrue(questionMapper.existsQuestionByName("approved-deleted"));
        assertFalse(questionMapper.existsQuestionByName("no-such-question"));
    }

    @Test
    void idで問題を全カラム取る() {
        Question q = questionMapper.getQuestionByIdForUpdate(idOf("approved"));

        assertEquals("approved", q.getName());
        assertEquals("s", q.getStatement());
        assertEquals("i", q.getExplanationInput());
        assertTrue(q.isApproved());
        assertEquals(ownerId, q.getCreatedUserId());
    }

    @Test
    void 削除済みの問題もidで取る() {
        assertTrue(questionMapper.getQuestionByIdForUpdate(idOf("approved-deleted")).isDeleted());
    }

    @Test
    void ないidならnull() {
        assertNull(questionMapper.getQuestionByIdForUpdate(-1));
    }

    @Test
    void 一覧の承認済みには開催前か開催中の大会で出題するかが入る() {
        addToTournament("approved", "after", false);
        addToTournament("approved", "before", true);
        addToTournament("approved-other", "before", false);
        addToTournament("approved-draft", "ongoing", false);

        assertEquals(List.of(false, true, true), questionMapper.getApprovedListItems("", null).stream()
                .map(QuestionListItemDto::isInUpcomingTournament).toList());
    }

    @Test
    void 開催前の大会に入っていれば開催前の大会がある() {
        addToTournament("approved", "before", false);
        assertTrue(questionMapper.isQuestionInUpcomingTournament(idOf("approved")));
    }

    @Test
    void 開催中の大会に入っていれば開催前の大会がある() {
        addToTournament("approved", "ongoing", false);
        assertTrue(questionMapper.isQuestionInUpcomingTournament(idOf("approved")));
    }

    @Test
    void 終了した大会だけなら開催前の大会はない() {
        addToTournament("approved", "after", false);
        assertFalse(questionMapper.isQuestionInUpcomingTournament(idOf("approved")));
    }

    @Test
    void 削除済みの大会だけなら開催前の大会はない() {
        addToTournament("approved", "before", true);
        assertFalse(questionMapper.isQuestionInUpcomingTournament(idOf("approved")));
    }

    @Test
    void どの大会にもなければ開催前の大会はない() {
        assertFalse(questionMapper.isQuestionInUpcomingTournament(idOf("approved")));
    }

    @Test
    void 終了と開催前の両方に入っていれば開催前の大会がある() {
        addToTournament("approved", "after", false);
        addToTournament("approved", "before", false);
        assertTrue(questionMapper.isQuestionInUpcomingTournament(idOf("approved")));
    }

    @Test
    void 承認済みの問題を論理削除して更新者と更新日時を入れる() {
        int id = idOf("approved");

        assertEquals(1, questionMapper.deleteApprovedQuestion(id, otherId));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT is_deleted, updated_user_id, updated_at FROM questions WHERE id = ?", id);
        assertEquals(true, row.get("is_deleted"));
        assertEquals(otherId, row.get("updated_user_id"));
        assertNotNull(row.get("updated_at"));
        assertFalse(names(questionMapper.getApprovedQuestions()).contains("approved"));
    }

    @Test
    void 承認済みなら下書きフラグが立っていても削除する() {
        assertEquals(1, questionMapper.deleteApprovedQuestion(idOf("approved-draft"), ownerId));
    }

    @Test
    void 承認済みでない問題は削除しない() {
        assertEquals(0, questionMapper.deleteApprovedQuestion(idOf("draft-owner"), ownerId));
        assertEquals(0, questionMapper.deleteApprovedQuestion(idOf("requested-owner"), ownerId));
        assertFalse(isDeleted("draft-owner"));
        assertFalse(isDeleted("requested-owner"));
    }

    @Test
    void 削除済みの問題は削除しない() {
        assertEquals(0, questionMapper.deleteApprovedQuestion(idOf("approved-deleted"), ownerId));
    }

    @Test
    void 開催前の大会に入っている問題は削除しない() {
        addToTournament("approved", "before", false);

        assertEquals(0, questionMapper.deleteApprovedQuestion(idOf("approved"), ownerId));
        assertFalse(isDeleted("approved"));
    }

    @Test
    void 終了した大会と削除済みの大会だけなら削除する() {
        addToTournament("approved", "after", false);
        addToTournament("approved", "before", true);

        assertEquals(1, questionMapper.deleteApprovedQuestion(idOf("approved"), ownerId));
    }

    @Test
    void リクエストがなければ承認待ちではない() {
        assertFalse(questionMapper.isQuestionAwaitingReview(idOf("draft-owner")));
    }

    @Test
    void 未審査の行があれば承認待ち() {
        addToRequest("requested-owner", "not_reviewed", false);
        assertTrue(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 保留の行があれば承認待ち() {
        addToRequest("requested-owner", "pending", false);
        assertTrue(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 拒否の行だけなら承認待ちではない() {
        addToRequest("requested-owner", "not_approved", true);
        assertFalse(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 送信前の許可の行があれば承認待ち() {
        addToRequest("requested-owner", "approved", false);
        assertTrue(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 送信前の拒否の行があれば承認待ち() {
        addToRequest("requested-owner", "not_approved", false);
        assertTrue(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 送信済みの保留の行があれば承認待ち() {
        addToRequest("requested-owner", "pending", true);
        assertTrue(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 拒否の後に未審査の行があれば承認待ち() {
        addToRequest("requested-owner", "not_approved", true);
        addToRequest("requested-owner", "not_reviewed", false);
        assertTrue(questionMapper.isQuestionAwaitingReview(idOf("requested-owner")));
    }

    @Test
    void 作成者は一度もリクエストしていない下書きを削除できる() {
        int id = idOf("draft-owner");

        assertEquals(1, questionMapper.deleteUnapprovedQuestion(id, ownerId));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT is_deleted, updated_user_id, updated_at FROM questions WHERE id = ?", id);
        assertEquals(true, row.get("is_deleted"));
        assertEquals(ownerId, row.get("updated_user_id"));
        assertNotNull(row.get("updated_at"));
    }

    @Test
    void 作成者は拒否された問題を削除できる() {
        addToRequest("requested-owner", "not_approved", true);
        assertEquals(1, questionMapper.deleteUnapprovedQuestion(idOf("requested-owner"), ownerId));
    }

    @Test
    void 承認待ちの問題は削除しない() {
        addToRequest("requested-owner", "not_reviewed", false);

        assertEquals(0, questionMapper.deleteUnapprovedQuestion(idOf("requested-owner"), ownerId));
        assertFalse(isDeleted("requested-owner"));
    }

    @Test
    void 送信前に許可された問題は作成者でも削除しない() {
        addToRequest("requested-owner", "approved", false);

        assertEquals(0, questionMapper.deleteUnapprovedQuestion(idOf("requested-owner"), ownerId));
        assertFalse(isDeleted("requested-owner"));
    }

    @Test
    void 作成者でなければ未承認の問題を削除しない() {
        assertEquals(0, questionMapper.deleteUnapprovedQuestion(idOf("draft-owner"), otherId));
        assertFalse(isDeleted("draft-owner"));
    }

    @Test
    void 未承認用では承認済みの問題を削除しない() {
        assertEquals(0, questionMapper.deleteUnapprovedQuestion(idOf("approved"), ownerId));
        assertFalse(isDeleted("approved"));
    }

    @Test
    void 未承認用では削除済みの問題を削除しない() {
        assertEquals(0, questionMapper.deleteUnapprovedQuestion(idOf("draft-deleted"), ownerId));
    }

    private boolean isDraft(String name) {
        return jdbcTemplate.queryForObject("SELECT is_draft FROM questions WHERE name = ?", Boolean.class, name);
    }

    @Test
    void リクエスト済みにする_自分の下書きなら更新する() {
        assertEquals(1, questionMapper.markQuestionAsRequested(idOf("draft-owner"), ownerId));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM questions WHERE name = 'draft-owner'");
        assertEquals(false, row.get("is_draft"));
        assertEquals(ownerId, row.get("updated_user_id"));
        assertNotNull(row.get("updated_at"));
        assertTrue(isDraft("draft-other"));
    }

    @Test
    void リクエスト済みにする_送信済みで拒否された問題なら更新する() {
        addToRequest("requested-owner", "not_approved", true);

        assertEquals(1, questionMapper.markQuestionAsRequested(idOf("requested-owner"), ownerId));
        assertFalse(isDraft("requested-owner"));
    }

    @Test
    void リクエスト済みにする_他人の問題は更新しない() {
        assertEquals(0, questionMapper.markQuestionAsRequested(idOf("draft-other"), ownerId));
        assertTrue(isDraft("draft-other"));
    }

    @Test
    void リクエスト済みにする_承認済みの問題は更新しない() {
        assertEquals(0, questionMapper.markQuestionAsRequested(idOf("approved-draft"), ownerId));
        assertTrue(isDraft("approved-draft"));
    }

    @Test
    void リクエスト済みにする_削除済みの問題は更新しない() {
        assertEquals(0, questionMapper.markQuestionAsRequested(idOf("draft-deleted"), ownerId));
        assertTrue(isDraft("draft-deleted"));
    }

    @Test
    void リクエスト済みにする_結果が未送信の問題は更新しない() {
        addToRequest("draft-owner", "not_approved", false);

        assertEquals(0, questionMapper.markQuestionAsRequested(idOf("draft-owner"), ownerId));
        assertTrue(isDraft("draft-owner"));
    }

    @Test
    void リクエスト済みにする_保留の問題は更新しない() {
        addToRequest("draft-owner", "pending", true);

        assertEquals(0, questionMapper.markQuestionAsRequested(idOf("draft-owner"), ownerId));
        assertTrue(isDraft("draft-owner"));
    }

    @Test
    void リクエスト済みにする_拒否後に再リクエストして結果待ちなら更新しない() {
        addToRequest("draft-owner", "not_approved", true);
        addToRequest("draft-owner", "not_reviewed", false);

        assertEquals(0, questionMapper.markQuestionAsRequested(idOf("draft-owner"), ownerId));
        assertTrue(isDraft("draft-owner"));
    }

    @Test
    void 許可した問題だけを承認済みにする() {
        int requestId = jdbcTemplate.queryForObject("INSERT INTO requests (description) VALUES ('r') RETURNING id", Integer.class);
        int otherRequestId = jdbcTemplate.queryForObject("INSERT INTO requests (description) VALUES ('r2') RETURNING id", Integer.class);
        String sql = "INSERT INTO request_questions (request_id, question_id, question_status) VALUES (?, ?, ?)";
        jdbcTemplate.update(sql, requestId, idOf("requested-owner"), "approved");
        jdbcTemplate.update(sql, requestId, idOf("requested-other"), "not_approved");
        jdbcTemplate.update(sql, otherRequestId, idOf("draft-owner"), "approved");

        int updated = questionMapper.approveRequestedQuestions(requestId);

        assertEquals(1, updated);
        Map<String, Object> approved = jdbcTemplate.queryForMap("SELECT * FROM questions WHERE name = 'requested-owner'");
        assertEquals(true, approved.get("is_approved"));
        assertNull(approved.get("updated_at"));
        assertEquals(false, jdbcTemplate.queryForObject("SELECT is_approved FROM questions WHERE name = 'requested-other'", Boolean.class));
        assertEquals(false, jdbcTemplate.queryForObject("SELECT is_approved FROM questions WHERE name = 'draft-owner'", Boolean.class));
    }

    @Test
    void 削除済みの問題もidで取れる() {
        assertEquals("approved-deleted", questionMapper.getQuestionById(idOf("approved-deleted")).getName());
        assertNull(questionMapper.getQuestionById(-1));
    }

    @Test
    void 自分以外に同じ名前の問題があるか調べる() {
        assertFalse(questionMapper.existsOtherQuestionByName("draft-owner", idOf("draft-owner")));
        assertTrue(questionMapper.existsOtherQuestionByName("draft-other", idOf("draft-owner")));
        // 論理削除済みも数える
        assertTrue(questionMapper.existsOtherQuestionByName("draft-deleted", idOf("draft-owner")));
        assertFalse(questionMapper.existsOtherQuestionByName("new-name", idOf("draft-owner")));
    }

    @Test
    void 開催中か終了した大会の出題に入っているか調べる() {
        addToTournament("approved", "before", false);
        addToTournament("approved-other", "ongoing", false);
        addToTournament("approved-draft", "after", true);

        assertFalse(questionMapper.isQuestionInStartedTournament(idOf("approved")));
        assertTrue(questionMapper.isQuestionInStartedTournament(idOf("approved-other")));
        // 削除済みの大会でも、採点結果が残るので含める
        assertTrue(questionMapper.isQuestionInStartedTournament(idOf("approved-draft")));
        assertFalse(questionMapper.isQuestionInStartedTournament(idOf("draft-owner")));
    }

    private Question edited(String name, int updatedUserId) {
        Question q = new Question();
        q.setId(idOf(name));
        q.setName(name + "-edited");
        q.setDifficulty(difficultyId);
        q.setNotes("new memo");
        q.setStatement("new s");
        q.setExplanationInput("new i");
        q.setExplanationOutput("new o");
        q.setUpdatedUserId(updatedUserId);
        return q;
    }

    @Test
    void 管理者は承認済みの問題を更新できる() {
        assertEquals(1, questionMapper.updateQuestion(edited("approved-other", ownerId), true));

        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT * FROM questions WHERE id = ?", idOf("approved-other-edited"));
        assertEquals("new memo", row.get("notes"));
        assertEquals("new s", row.get("statement"));
        assertEquals("new i", row.get("explanation_input"));
        assertEquals("new o", row.get("explanation_output"));
        assertEquals(ownerId, row.get("updated_user_id"));
        assertNotNull(row.get("updated_at"));
        assertEquals(true, row.get("is_approved"));
        assertEquals(otherId, row.get("created_user_id"));
    }

    @Test
    void 作成者は未承認の問題を更新でき状態は変わらない() {
        assertEquals(1, questionMapper.updateQuestion(edited("draft-owner", ownerId), false));
        assertEquals(1, questionMapper.updateQuestion(edited("requested-owner", ownerId), false));

        assertTrue(isDraft("draft-owner-edited"));
        assertFalse(isDraft("requested-owner-edited"));
    }

    @Test
    void 権限のない更新は0件になる() {
        // 管理者でない人の承認済み、作成者でない人の未承認、管理者でも他人の未承認、削除済み
        assertEquals(0, questionMapper.updateQuestion(edited("approved", ownerId), false));
        assertEquals(0, questionMapper.updateQuestion(edited("draft-other", ownerId), false));
        assertEquals(0, questionMapper.updateQuestion(edited("draft-other", ownerId), true));
        assertEquals(0, questionMapper.updateQuestion(edited("approved-deleted", ownerId), true));
    }

    @Test
    void 開催中か終了した大会の問題は更新しない() {
        addToTournament("approved", "ongoing", false);
        addToTournament("approved-other", "before", false);

        assertEquals(0, questionMapper.updateQuestion(edited("approved", ownerId), true));
        assertEquals(1, questionMapper.updateQuestion(edited("approved-other", ownerId), true));
    }
}
