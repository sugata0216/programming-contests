# Judge0 セットアップガイド（Windows）

採点に使う Judge0 を、自分の PC の Docker で動かす手順です。アプリからは `http://localhost:2358` の API を呼びます。

Judge0 の起動に必要なファイルは、リポジトリに入っています。

| ファイル | 内容 |
| --- | --- |
| `compose.yaml`（プロジェクト直下） | Judge0 のコンテナ（server、workers、db、redis）の定義 |
| `docker/judge0/judge0.conf` | Judge0 の設定。Windows 向けに設定済みなので、書き換えなくてよい。パスワードとメモリの上限はここに書かない（書くと `.env` の値が空で上書きされる） |
| `.env`（プロジェクト直下、追跡しない） | Judge0 のパスワードとメモリの上限。各自で書く |

## 前提

- Windows 11 と Docker Desktop
- コマンドは cmd（コマンドプロンプト）で、プロジェクト直下で実行する。PowerShell では curl の JSON が正しく送られない

## セットアップ

### 1. `.env` にパスワードとメモリの上限を書く

プロジェクト直下の `.env`（アプリの DB の設定と同じファイル）に、次の6行を足します。

```dotenv
JUDGE0_REDIS_PASSWORD=your-redis-password
JUDGE0_POSTGRES_PASSWORD=your-postgres-password
JUDGE0_MAX_MEMORY_LIMIT=
JUDGE0_MEMORY_LIMIT_DEFAULT=
JUDGE0_MEMORY_LIMIT_JAVA=
JUDGE0_MEMORY_LIMIT_JAVASCRIPT=
```

- パスワードの2行は、ランダムな英数字にし、2つは別のものにします。
- メモリの上限（KB）の4行は、リポジトリに書いていないので、チームで決めた値を書きます。意味は「実行時間とメモリの上限」と「言語ごとの値」にあります。

パスワードは Judge0 の中だけで使うので、覚えておく必要はありません。ただし、一度起動したあとで `JUDGE0_POSTGRES_PASSWORD` を変えると、Judge0 が自分の DB に接続できなくなります（「困ったとき」を参照）。

### 2. 起動する

Docker Desktop を起動してから実行します。

```bash
docker compose up -d
```

初回はイメージのダウンロードに数分かかります。db と redis の準備ができてから、server と workers が起動します。

### 3. 動作を確かめる

起動してから API が応答するまで、数十秒かかります。

```bash
curl -s -X POST "http://localhost:2358/submissions?wait=true" -H "Content-Type: application/json" -d "{\"source_code\":\"print(1+1)\",\"language_id\":71}"
```

結果に `"description":"Accepted"` が含まれていれば完了です。

## 毎日の使い方

| やりたいこと | コマンド |
| --- | --- |
| 止める | `docker compose stop` |
| 再開する | `docker compose start` |
| `judge0.conf` か `.env` を変えた | `docker compose up -d --force-recreate` |

Docker Desktop を起動すると Judge0 も立ち上がります。`docker compose down` はコンテナを削除するので、止めるときは `stop` を使ってください。

## 実行時間とメモリの上限

提出で `cpu_time_limit` や `memory_limit` を指定しないときは、次の値が使われます。時間の上限は `judge0.conf` に、メモリの上限は `.env` に書きます。

| 項目 | 値 | 意味 |
| --- | --- | --- |
| `CPU_TIME_LIMIT` | `2` | CPU 時間の上限（秒） |
| `WALL_TIME_LIMIT` | `5` | 起動から終了までの時間の上限（秒） |
| `MEMORY_LIMIT` | `.env` の `JUDGE0_MEMORY_LIMIT_DEFAULT` | メモリの上限（KB） |
| `MAX_MEMORY_LIMIT` | `.env` の `JUDGE0_MAX_MEMORY_LIMIT` | 提出で指定できる `memory_limit` の最大値（KB） |

この環境では、CPU 時間が上限を超えても、プログラムはその場では止まりません。終了したあとに `Time Limit Exceeded` と判定されます。無限ループのように終わらないプログラムは、`WALL_TIME_LIMIT` の時間がたつと止められ、`Time Limit Exceeded` になります。

## 言語ごとの値

アプリは、提出ごとに言語に合わせた `memory_limit`（KB）を Judge0 に渡します。値はリポジトリに入れず、環境変数（`.env` など、セットアップの1）で渡します。`application.properties` の `judge0.memory-limit.*` には既定値がないので、次の表の3つの環境変数は必須です。Judge0 を呼ぶコードができると、3つのどれかがないとアプリが起動できなくなります。

| 言語 | `language_id` | 環境変数 |
| --- | --- | --- |
| Python | 71 | `JUDGE0_MEMORY_LIMIT_DEFAULT` |
| PHP | 68 | 同上 |
| C | 50 | 同上 |
| C++ | 54 | 同上 |
| C# | 51 | 同上 |
| JavaScript | 63 | `JUDGE0_MEMORY_LIMIT_JAVASCRIPT` |
| Java | 62 | `JUDGE0_MEMORY_LIMIT_JAVA` |

- `memory_limit` は、実際に使うメモリではなく、予約分も含めたアドレス空間の上限です。Java と JavaScript は、実際に使うメモリは少なくても、起動時に大きく予約するため、`JUDGE0_MEMORY_LIMIT_DEFAULT` よりずっと大きな値が必要です。小さすぎると起動できません。
- Java は PC のメモリが多いほど大きく予約するので、必要な値は PC によって変わります（「困ったとき」を参照）。
- 全言語を Java の値にそろえると、C などがメモリを大量に使えるようになり、メモリの上限が意味をなさなくなります。そのため、言語ごとに分けています。
- どの値も、`JUDGE0_MAX_MEMORY_LIMIT` 以下にします。

## 困ったとき

| 症状 | 直し方 |
| --- | --- |
| `failed to connect to the docker API` | Docker Desktop を起動する |
| `.env に JUDGE0_... を書いてください` | プロジェクト直下の `.env` に、エラーに出た項目を足す（セットアップの1） |
| `port is already allocated`（2358） | 以前の手順で作った Judge0 が動いている。そのフォルダで `docker compose stop` を実行してから起動し直す |
| `service "db" has no container to start` | `docker compose up -d` で作り直す |
| `Internal Error` と `/box/script.py` のエラー | `judge0.conf` の `ENABLE_PER_PROCESS_...` の2つが `true` か確かめて、`docker compose up -d --force-recreate` |
| Java が `Runtime Error` で、`Could not reserve enough space` や `pthread_create failed` が出る | `memory_limit` が足りない。`JUDGE0_MEMORY_LIMIT_JAVA` を大きくして、アプリを起動し直す。`JUDGE0_MAX_MEMORY_LIMIT` を超えるときは、`JUDGE0_MAX_MEMORY_LIMIT` も同じだけ大きくして、`docker compose up -d --force-recreate` |
| `judge0.conf` や `.env` の変更が反映されない | `docker compose up -d --force-recreate` |
| `JUDGE0_POSTGRES_PASSWORD` を変えたら起動しなくなった | DB は最初のパスワードのまま。`.env` を元の値に戻すか、`docker compose down -v` で DB ごと消して作り直す（過去の提出結果も消える） |
