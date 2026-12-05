# 環境構築手順

## 手順0

PostgreSQLのパスワードを覚えておく

## 手順1

次のコマンドでリポジトリをcloneする

```bash
git clone git@github.com:sugata0216/programming-contests.git
```

## 手順2

cloneしたリポジトリをIntelliJ IDEAで開く

## 手順3

次のコマンドでデータベースを作成する（パスワードを聞かれたら手順0のパスワードを入力する）

```bash
psql -U postgres -h localhost -c "CREATE DATABASE programming_contests;"
```

## 手順4

プロジェクト直下に`.env`ファイルを配置し以下のように記述する

```dotenv
DATABASE_HOST=localhost
DATABASE_PORT=5432
DATABASE_NAME=programming_contests
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=your-password-here
JUDGE0_REDIS_PASSWORD=your-redis-password
JUDGE0_POSTGRES_PASSWORD=your-postgres-password
JUDGE0_MAX_MEMORY_LIMIT=
JUDGE0_MEMORY_LIMIT_DEFAULT=
JUDGE0_MEMORY_LIMIT_JAVA=
JUDGE0_MEMORY_LIMIT_JAVASCRIPT=
QUESTION_IMAGE_DIR=uploads/question-images
```

- `JUDGE0_REDIS_PASSWORD` と `JUDGE0_POSTGRES_PASSWORD` は、Judge0 の中だけで使うパスワードです。ランダムな英数字を、2つ別々に書きます。
- `MEMORY_LIMIT` を含む4行は、Judge0 とアプリが使うメモリの上限（KB）です。値はリポジトリに書いていないので、チームで決めた値を書きます。値の意味は [judge0_setup_guide.md](judge0_setup_guide.md) の「言語ごとの値」にあります。
- `QUESTION_IMAGE_DIR` は、問題の画像を保存するディレクトリです。上の例のとおり、プロジェクト直下からの相対パスで `uploads/question-images` と書きます。先頭に `/` を付けると、ドライブ直下（`C:/uploads/...`）の意味になるので付けません。相対パスはアプリを起動したディレクトリを起点にするので、プロジェクト直下で起動します（IDE から起動する場合は、作業ディレクトリをプロジェクト直下にします）。ディレクトリがなければ、保存するときに作られます。`uploads/` は Git で追跡されないので、アップロードした画像がコミットに混ざることはありません。アプリの起動と `@SpringBootTest` のテストに必要です。

## 手順5

IntelliJ内のMavenメニューから「すべてのMavenプロジェクトを再ロード」する

## 手順6

[judge0_setup_guide.md](judge0_setup_guide.md)に従ってJudge0の環境を構築する
