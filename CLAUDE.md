# CLAUDE.md

## プロジェクト概要

Spring Boot 4.1.2、Java 17、Maven のプロジェクトです。まだクラスがないパッケージには、ディレクトリを残すために `.gitkeep` を置いています。

- 主な依存: Spring Web MVC、Thymeleaf、Spring JDBC、MyBatis（4.0.1）、PostgreSQL ドライバ、Spring Mail、Bean Validation、springboot4-dotenv、Lombok、DevTools
- Spring Security は有効です。URL ごとのアクセス制御は `security/SecurityConfig.java` に、コメント付きでまとめています。`thymeleaf-extras-springsecurity6` は pom.xml にコメントアウトのまま残っています。
- パッケージの枠: `controller`、`service`、`repository`、`mapper`、`entity`、`form`、`dto`、`security`、`viewmodel`、`util`、`exception`（`exception/handler`）。ビューモデルは entity 名 + `ViewModel` で、画面に表示するためだけの値を持ち、service で詰め替えます。ただし、選択肢に使うだけのマスタ（難易度、言語）は、entity のまま `Model` に入れてよいです。
- 採点（提出コードの実行）には Judge0 を使います。開発時は各自の PC の Docker で動かし（プロジェクト直下の `compose.yaml` と `docker/judge0/judge0.conf`。パスワードとメモリの上限は `judge0.conf` に書かず、`.env` の `JUDGE0_REDIS_PASSWORD`、`JUDGE0_POSTGRES_PASSWORD`、`JUDGE0_MEMORY_LIMIT_DEFAULT`、`JUDGE0_MAX_MEMORY_LIMIT` を `compose.yaml` が渡す）、アプリは `util/Judge0Client` から、`judge0.base-url`（環境変数 `JUDGE0_BASE_URL`、既定は `http://localhost:2358`）の batch API を呼びます。提出時の `memory_limit` は言語ごとに `application.properties` の `judge0.memory-limit.*`（`default`、`java`、`javascript`）で読み、service が言語に合わせて選んで `Judge0Client` に渡します（Java と JavaScript は大きい値が必要）。値はリポジトリに入れないため、`application.properties` に既定値を書かず、環境変数で渡します。
- データアクセスは MyBatis を使います。`mybatis.configuration.map-underscore-to-camel-case=true` なので、`snake_case` のカラムは `camelCase` のフィールドに自動で対応します。
- `spring.sql.init.mode=always` なので、起動のたびに `src/main/resources/schema.sql` が実行されます（`@SpringBootTest` のテストでも実行されます）。各テーブルは `CREATE TABLE IF NOT EXISTS` で作るため、既存のテーブルの定義は変わりません。定義を変えた場合は、`ALTER TABLE` かテーブルの作り直しが必要です。テーブル定義を変えるときは、`schema.sql` と [docs/db.md](docs/db.md) の両方を直します。
- 起動のたびに `schema.sql` の後で `src/main/resources/data.sql` が実行され、難易度と言語の初期データが入ります。同じ名前の行（言語は、同じ名前か同じ `judge0_language_id` の行）がないときだけ入れるので、既存の行は変わりません。値を変えるときは `UPDATE` を足します。テストでも読み込みます。
- テスト: JUnit 5 を使います。mapper は `@MybatisTest` と PostgreSQL（`test` プロファイル、`src/test/resources/application-test.properties`。接続先は環境変数 `PGHOST`、`PGPORT`、`PGDATABASE`、`PGUSER`、`PGPASSWORD`）で、service は Mockito で repository（と util）をモックしてテストします。controller と `SecurityConfig` は `@WebMvcTest` でテストします（DB は使いません。controller は service を、`SecurityConfig` は repository を `@MockitoBean` にします）。util のクラスと `LoginUserDetails` は、Spring を使わずに JUnit だけでテストします。`@SpringBootTest` のテストは、コンテキストの起動の確認だけで、同じ `test` プロファイルを使います。

## 実装の決まり

### 層と DI

- 呼び出しは controller → service → repository → mapper の一方向で、層を飛ばしません。
- 各層は、ひとつ下の層だけを `private final` のフィールドに持ち、コンストラクタで受け取ります。どの部品を使っているかがコードを見て一目でわかるように、コンストラクタは手で書きます。`@RequiredArgsConstructor` やフィールドへの `@Autowired` は使いません。
- `util` には `@Component` を付けたクラスを置き、DB 以外の入出力（ファイルの読み書きなど）や、層をまたいで使う処理を書きます。service は、repository に加えて util をフィールドに持ってよいです。controller・repository・mapper からは util を使いません。部品が使う enum や定数（`ImageType` など）は、`@Component` なしで置いてよいです。

### mapper・repository・service

- `mapper` には `@Mapper` を付けたインターフェースを置きます。SQL は XML ファイルではなく、メソッドに `@Select`、`@Insert`、`@Update`、`@Delete` で書きます。
- `repository` には `@Repository` を付けたクラスを置き、mapper を呼び出します。
- `@Transactional` は service のメソッドに付けますが、INSERT・UPDATE・DELETE を含み、かつ SQL を2件以上発行する場合だけにします（ループで同じ SQL を何度も発行する場合も含みます）。SELECT だけのメソッドや、SQL が1件だけのメソッドには付けません。

### controller

- ページは `@Controller` と Thymeleaf で描く MPA です。画像の配信だけは、`@Controller` のメソッドが `ResponseEntity` で画像を返します。
- 画面を移らずに結果を返す操作（問題の試し実行など）だけは、JSON を返す API にします。API は `controller/api` に `@RestController` で置き、URL は運営側を `/api/admin/**`、利用者側を `/api/**` にします（`SecurityConfig` がロールで絞ります）。CSRF は有効のままで、画面の JS は `_csrf` の meta タグのトークンをヘッダーで送ります。
- ヘッダーのある画面を返すメソッドは、`@AuthenticationPrincipal LoginUserDetails` を受け取り、`UserService#toViewModel` の結果を `loginUser` という名前で `Model` に入れます。

### form・dto

- 入力は entity で直接受けません。画面の入力は `form` のクラスで受け、service で entity に詰め替えます。
- mapper で JOIN などの複雑な SQL を使い、entity にないフィールドを取得するときは、その結果を `dto` のクラスにまとめて返します。画面に出すときは、entity と同じく service で ViewModel に詰め替えます。

### 入力チェック

- 形式のチェック（必須、文字数、使える文字など）も業務のチェック（重複、パスワードの一致など）も、service に `if` 文で書きます。最初に引っかかったところで例外を投げます。大会の URL の重複は、事前に存在を確認したうえで、確認の後に同時に登録された場合に備えて、登録時の `DuplicateKeyException` も同じ `DuplicateTournamentUrlException` に変えます（`TournamentService#createTournament` と `#updateTournament`）。問題名の重複は、事前の確認だけで `InvalidQuestionInputException` を投げます。`@Valid` と Bean Validation のアノテーションは、今は使いません。
- 確認の後で状態が変わると困る更新（問題の削除。`QuestionService#deleteQuestion`）は、`@Transactional` のメソッドの中で対象の行を `SELECT ... FOR UPDATE` で読んでロックしてから確認します。UPDATE の WHERE にも確認と同じ条件を入れ、更新件数が 0 件なら確認をやり直して、当てはまる例外を投げます。
- 画面のフォームでの入力エラーは、service が独自の例外を投げ、`@ControllerAdvice` のハンドラが受けます。ハンドラはフォームの画面へリダイレクトし、エラーの文言と入力値（ファイルを除く）をフラッシュ属性で渡します。一覧の画面から操作する入力（ユーザー管理画面のロール変更。自分自身のロール変更の拒否も含む）は、一覧の画面へリダイレクトし、エラーの文言だけを渡します。controller では try-catch しません。

### 例外処理

- service は、入力エラー、見つからない、権限がない、を独自の例外（`exception` パッケージ）で投げます。
- ハンドラは `exception/handler` に置き、例外ごとに1つのクラスにします。名前は例外名 + `Handler` です（例: `UserNotFoundExceptionHandler`）。
- ハンドラは `@ControllerAdvice` で「見つからない」「権限がない」「入力エラー」「大会の URL の重複」を受け、一覧ページやフォームの画面などへリダイレクトし、フラッシュ属性でエラーの文言を表示させます（フォームの画面へ戻す入力エラーと大会の URL の重複では、入力値も渡します）。
- API の例外は、`@RestControllerAdvice(assignableTypes = …)` のハンドラで受け、HTTP のステータス（入力エラーは 400 など）と `{"message": 文言}` の JSON を返します（例: `InvalidTrialRunInputExceptionHandler`）。
- フラッシュ属性の名前は、成功の文言は `successMessage`、エラーの文言は `errorMessage` にします。
- 決まった画面へリダイレクトするハンドラで、例外がほかの画面からも投げられうるもの（`QuestionNotFoundException` など、名前が一般的なもの）は、`@ControllerAdvice(assignableTypes = …)` で効く controller を絞ります（例: 問題の削除の4つのハンドラは `AdminQuestionController` だけ）。
- 例外として、画像の配信で画像が見つからない場合は、`QuestionImageNotFoundExceptionHandler` がリダイレクトせずに 404 を返します。
- URL 単位のロール制御で権限がない場合は、`SecurityConfig` により Spring Boot 標準の 403 になります。service が投げる独自の例外をリダイレクトで受けるこの決まりの対象外です。
- `Exception` をまとめて受け取る処理は書きません。予期しないエラーは Spring Boot の標準の動き（エラーページ）に任せます。

## 仕様

学内向けのプログラミング大会プラットフォームを作ります。仕様は docs/ にあります。機能を実装・変更するときは、まず [docs/spec.md](docs/spec.md)（概要・決定事項・保留中の点・各ドキュメントへの案内）を読み、必要に応じて次を参照してください。

- [docs/requirements.md](docs/requirements.md): ロール、機能要件、業務ルール
- [docs/screens.md](docs/screens.md): 画面一覧
- [docs/db.md](docs/db.md): テーブル定義
- [docs/setup.md](docs/setup.md): 環境構築手順（開発者向け）
- [docs/judge0_setup_guide.md](docs/judge0_setup_guide.md): Judge0 のセットアップ手順（Windows + Docker Desktop）

仕様に書かれていないことや、spec.md の「保留・未決事項」に挙がっている点を決める必要が出たら、実装の前にユーザーに確認してください。

## コマンド

Maven Wrapper（Maven 3.10.1）を使います。cmd では `mvnw`、Git Bash では `./mvnw` を使ってください。

設定は環境変数で渡します。springboot4-dotenv が入っているので、プロジェクト直下の `.env` に書いても読み込まれます（`.env` は `.gitignore` で追跡対象外）。

| 環境変数 | 用途 | 起動 | テスト |
|---|---|---|---|
| `DATABASE_HOST`、`DATABASE_PORT`、`DATABASE_NAME`、`DATABASE_USERNAME`、`DATABASE_PASSWORD` | アプリの DB の接続先 | 必要 | 不要 |
| `PGHOST`、`PGPORT`、`PGDATABASE`、`PGUSER`、`PGPASSWORD` | テストの DB の接続先（`test` プロファイル） | 不要 | 必要（mapper と `@SpringBootTest` のテスト） |
| `QUESTION_IMAGE_DIR` | 問題の画像を保存するディレクトリ | 必要 | 不要（`test` プロファイルが `target/test-question-images` を使う） |
| `JUDGE0_MEMORY_LIMIT_DEFAULT`、`JUDGE0_MEMORY_LIMIT_JAVA`、`JUDGE0_MEMORY_LIMIT_JAVASCRIPT` | Judge0 に渡すメモリの上限 | 必要 | 不要（`test` プロファイルが仮の値を使う） |
| `JUDGE0_BASE_URL` | Judge0 の API の URL | 任意（既定は `http://localhost:2358`） | 不要 |

DB を使うには、接続できる PostgreSQL も必要です。手順の詳細は [docs/setup.md](docs/setup.md) にあります。採点を動かすには Judge0 も必要です。立ち上げ方は [docs/judge0_setup_guide.md](docs/judge0_setup_guide.md) にあります（問題の試し実行に必要です。アプリの起動とテストには不要です）。

```bash
./mvnw spring-boot:run                 # アプリを起動
./mvnw test                            # 全テストを実行
./mvnw test -Dtest=ProgrammingContestsApplicationTests            # 1クラスだけ実行
./mvnw test -Dtest=ProgrammingContestsApplicationTests#contextLoads  # 1メソッドだけ実行
./mvnw package                         # 実行可能 JAR を target/ に生成
```

lint やフォーマッタの設定はありません。

## 注意点

- `.gitignore` は許可リスト方式です。先頭の `*` ですべて無視し、`!` で指定したファイル（`pom.xml`、`src/`、`mvnw` など）だけを追跡します。`src/` 配下は `!/src/**` でまとめて許可しているので、新しいファイルも自動で追跡されます。一方、トップレベル、`docs/`、`docker/`（どれもファイルを1つずつ指定）に作ったファイルやディレクトリは、`.gitignore` に `!/<パス>` を追加しない限り追跡されません。
- ユーザーが明示的に指示しない限り、`.gitignore` に新しいファイルやディレクトリを追加しないでください。
- `.gitattributes` で改行コードを固定しています（`mvnw` と `docker/judge0/judge0.conf` は LF、`*.cmd` は CRLF）。`judge0.conf` は Judge0 が bash で読み込むので、CRLF だと値の末尾に `\r` が付き、server が起動できなくなります。

## 作業の進め方
- 場所が分からない調査や広い範囲の検索は Explore に任せ、返ってきた `パス:行番号` の箇所だけ読む
- 場所が分かっている小さな確認は直接読んでよい
- 実装が終わったら checker でレビューし、「修正必須」がなくなってから完了とする
