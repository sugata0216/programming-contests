// 問題の登録・編集の画面の試し実行。
// POST で受け付けて Judge0 のトークンを受け取り、1秒おきに GET で結果を取りに行く。
// 全件の結果がそろうか、POST から30秒たったら問い合わせをやめ、ボタンを押せるように戻す。
document.addEventListener("DOMContentLoaded", function () {

    const API_URL = "/api/admin/trial-runs";
    const POLL_INTERVAL_MS = 1000;
    const TIMEOUT_MS = 30000;
    const TIMEOUT_MESSAGE =
        "30秒たっても結果がそろいませんでした。混み合っている可能性があります。しばらくしてからもう一度試してください";

    const runButton = document.getElementById("runButton");
    const area = document.querySelector(".execution-area");
    const count = area.querySelector(".execution-count");

    // 見本の結果の行は消し、試し実行するまで何も出さない
    clearResults();

    runButton.addEventListener("click", run);

    async function run() {
        const sourceCode = document.getElementById("sampleCode").value;
        const testcases = readTestcases();

        runButton.disabled = true;
        clearResults();
        const rows = testcases.map(function (testcase, i) {
            return addRow(i + 1, testcase.expectedOutput);
        });
        updateCount(0, testcases.length);

        const startedAt = Date.now();
        let tokens;
        try {
            const response = await fetch(API_URL, {
                method: "POST",
                signal: remainingSignal(startedAt),
                headers: Object.assign({"Content-Type": "application/json"}, csrfHeader()),
                body: JSON.stringify({
                    languageId: Number(document.getElementById("languageSelect").value),
                    sourceCode: sourceCode,
                    testcases: testcases
                })
            });
            const body = await response.json();
            if (!response.ok) {
                finish(body.message);
                return;
            }
            tokens = body.tokens;
        } catch (e) {
            finish(e.name === "TimeoutError" ? TIMEOUT_MESSAGE
                : "試し実行を送れませんでした。しばらくしてからもう一度試してください");
            return;
        }

        poll(tokens, rows, startedAt);
    }

    async function poll(tokens, rows, startedAt) {
        if (Date.now() - startedAt >= TIMEOUT_MS) {
            finish(TIMEOUT_MESSAGE);
            return;
        }
        try {
            const response = await fetch(API_URL + "?tokens=" + tokens.join(","), {signal: remainingSignal(startedAt)});
            const body = await response.json();
            if (!response.ok) {
                finish(body.message);
                return;
            }
            let finished = 0;
            body.results.forEach(function (result, i) {
                showResult(rows[i], result);
                if (result.finished) {
                    finished++;
                }
            });
            updateCount(finished, rows.length);
            if (finished === rows.length) {
                finish(null);
                return;
            }
        } catch (e) {
            finish(e.name === "TimeoutError" ? TIMEOUT_MESSAGE
                : "結果を取得できませんでした。しばらくしてからもう一度試してください");
            return;
        }
        setTimeout(function () {
            poll(tokens, rows, startedAt);
        }, POLL_INTERVAL_MS);
    }

    // 応答が返らないまま止まっても30秒で打ち切れるよう、残り時間で fetch を打ち切る
    function remainingSignal(startedAt) {
        return AbortSignal.timeout(Math.max(1, TIMEOUT_MS - (Date.now() - startedAt)));
    }

    // 入力例・出力例とテストケースを、画面の順に読む（入力例・出力例も採点に使うテストケース）
    function readTestcases() {
        const items = document.querySelectorAll("#exampleList .example-item, #testList .test-item");
        return Array.from(items).map(function (item) {
            const textareas = item.querySelectorAll("textarea");
            return {stdin: textareas[0].value, expectedOutput: textareas[1].value};
        });
    }

    function csrfHeader() {
        const token = document.querySelector('meta[name="_csrf"]');
        const header = document.querySelector('meta[name="_csrf_header"]');
        const headers = {};
        if (token && header) {
            headers[header.content] = token.content;
        }
        return headers;
    }

    function clearResults() {
        area.querySelectorAll(".execution-result, .execution-message").forEach(function (element) {
            element.remove();
        });
        count.textContent = "";
    }

    function updateCount(finished, total) {
        count.textContent = finished + " / " + total + " 完了";
    }

    // テストケース1件の行を、順番待ちの状態で足す
    function addRow(number, expectedOutput) {
        const row = document.createElement("div");
        row.className = "execution-result";
        const label = document.createElement("span");
        const time = document.createElement("small");
        row.append(label, time);
        area.appendChild(row);
        const state = {row: row, label: label, time: time, number: number, expectedOutput: expectedOutput};
        label.textContent = "テストケース" + number + "　順番待ち";
        return state;
    }

    function showResult(state, result) {
        state.label.textContent = "テストケース" + state.number + "　" + result.statusLabel;
        state.time.textContent = result.time ? "実行時間 " + result.time + "秒" : "";
        if (!result.finished || state.row.dataset.done) {
            return;
        }
        state.row.dataset.done = "true";
        state.row.classList.add(result.status === "ACCEPTED" ? "success" : "error");
        if (result.status === "WRONG_ANSWER") {
            state.row.appendChild(outputs(state.expectedOutput, result.stdout));
        } else if (result.message) {
            const message = document.createElement("pre");
            message.textContent = result.message;
            state.row.appendChild(message);
        }
    }

    // 不正解の行に、期待出力と実際の出力を並べる
    function outputs(expected, actual) {
        const box = document.createElement("div");
        box.className = "error-output";
        box.append(output("期待出力", expected), output("実際の出力", actual || ""));
        return box;
    }

    function output(labelText, value) {
        const wrapper = document.createElement("div");
        const label = document.createElement("label");
        label.textContent = labelText;
        const text = document.createElement("textarea");
        text.readOnly = true;
        text.value = value;
        wrapper.append(label, text);
        return wrapper;
    }

    // message があれば結果の欄に出し、ボタンを押せるように戻す
    function finish(message) {
        if (message) {
            const element = document.createElement("p");
            element.className = "execution-message";
            element.textContent = message;
            area.appendChild(element);
        }
        runButton.disabled = false;
    }
});
