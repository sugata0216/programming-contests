
/* ==========================
   画面切り替え
========================== */

function switchScreen(screenId) {

    document.querySelectorAll(".screen").forEach(screen => {
        screen.classList.remove("active");
    });

    document.getElementById(screenId).classList.add("active");

    // Monaco Editorの表示サイズを再調整
    setTimeout(() => {

        if (editor1) {
            editor1.layout();
        }

        if (editor2) {
            editor2.layout();
        }

    }, 150);

}


/* ==========================
   Monaco Editor
========================== */

let editor1;
let editor2;

const defaultCode = `a = int(input())
b = int(input())

for x in range(a, b + 1):
    if x % 3 == 0 and x % 5 == 0:
        print('FizzBuzz')
    elif x % 3 == 0:
        print('Fizz')
    elif x % 5 == 0:
        print('Buzz')
    else:
        print(x)
`;

function toMonacoLanguage(name) {
    const key = (name || "").trim().toLowerCase();
    const languages = {
        "c++": "cpp",
        "c#": "csharp",
        "javascript": "javascript",
        "java": "java",
        "python": "python",
        "php": "php"
    };
    return languages[key] || key;
}

function selectedMonacoLanguage() {
    const select = document.getElementById("language1");
    const option = select?.selectedOptions[0];
    return toMonacoLanguage(option?.dataset.editorLanguage || option?.textContent);
}

require.config({
    paths: {
        vs: "https://cdnjs.cloudflare.com/ajax/libs/monaco-editor/0.52.2/min/vs"
    }
});

require(["vs/editor/editor.main"], function () {
    const editorElement = document.getElementById("editor1");
    const initialCode = editorElement.dataset.initialCode || defaultCode;

    editor1 = monaco.editor.create(editorElement, {
        value: initialCode,
        language: selectedMonacoLanguage(),
        theme: "vs-dark",
        automaticLayout: true,
        fontSize: 14,
        minimap: { enabled: false },
        scrollBeyondLastLine: false
    });

    editor2 = monaco.editor.create(document.getElementById("editor2"), {
        value: initialCode,
        language: selectedMonacoLanguage(),
        theme: "vs-dark",
        automaticLayout: true,
        fontSize: 16,
        readOnly: true,
        minimap: { enabled: false },
        scrollBeyondLastLine: false,
        lineNumbers: "on",
        wordWrap: "off"
    });
});

document.getElementById("language1").addEventListener("change", function () {
    if (!editor1) return;

    const language = selectedMonacoLanguage();
    monaco.editor.setModelLanguage(editor1.getModel(), language);

    if (editor2) {
        monaco.editor.setModelLanguage(editor2.getModel(), language);
    }
});


/* ==========================
   提出確認ポップアップ
========================== */

function openSubmitModal() {

    document.getElementById("submitModal")
        .classList.add("show");

}


function closeSubmitModal() {

    document.getElementById("submitModal")
        .classList.remove("show");

}


/* ==========================
   提出確定
========================== */

function confirmSubmit() {

    closeSubmitModal();

    document.getElementById("successModal")
        .classList.add("show");

}


/* ==========================
   結果画面へ移動
========================== */

function goToResultPage() {

    window.location.href = "/user/contest-result";

}


/* ==========================
   テスト実行
========================== */

async function runTest() {
    const screen = document.getElementById("codingScreen");
    const button = document.querySelector(".run-button");
    const select = document.getElementById("language1");
    const list = document.getElementById("testCaseList");
    const output = document.getElementById("testOutputText");
    const status = document.getElementById("testStatus");

    if (!editor1) {
        output.textContent = "コードエディタを準備できませんでした。";
        return;
    }

    const runUrl = screen.dataset.runUrl;
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
    const headers = { "Content-Type": "application/json" };

    if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
    }

    button.disabled = true;
    list.replaceChildren();
    output.textContent = "テストケースを送信しています…";
    status.textContent = "実行中";

    try {
        // POST: コードと言語IDを送り、Judge0のトークンを受け取る
        const postResponse = await fetch(runUrl, {
            method: "POST",
            headers,
            body: JSON.stringify({
                sourceCode: editor1.getValue(),
                languageId: Number(select.value)
            })
        });

        const postBody = await readJson(postResponse);
        if (!postResponse.ok) {
            throw new Error(postBody.message || `実行に失敗しました (${postResponse.status})`);
        }

        const tokens = postBody.tokens;
        if (!Array.isArray(tokens) || tokens.length === 0) {
            throw new Error("実行トークンを取得できませんでした。");
        }

        const startedAt = Date.now();

        // GET: 結果がすべて揃うまで1秒ごとに確認
        while (Date.now() - startedAt < 30000) {
            const query = encodeURIComponent(tokens.join(","));
            const getResponse = await fetch(`${runUrl}?tokens=${query}`);
            const resultBody = await readJson(getResponse);

            if (!getResponse.ok) {
                throw new Error(resultBody.message || `結果取得に失敗しました (${getResponse.status})`);
            }

            renderTestResults(resultBody.results);

            if (resultBody.results.every(result => result.finished)) {
                return;
            }

            await new Promise(resolve => setTimeout(resolve, 1000));
        }

        throw new Error("結果の取得がタイムアウトしました。");
    } catch (error) {
        output.textContent = error.message || "テストの実行に失敗しました。";
        status.textContent = "失敗";
    } finally {
        button.disabled = false;
    }
}

async function readJson(response) {
    const text = await response.text();
    if (!text) return {};

    try {
        return JSON.parse(text);
    } catch {
        return { message: text };
    }
}

function renderTestResults(results) {
    const list = document.getElementById("testCaseList");
    const output = document.getElementById("testOutputText");
    const title = document.getElementById("selectedTestName");
    const status = document.getElementById("testStatus");
    const score = document.getElementById("testScore");

    const activeIndex = Number(list.dataset.activeIndex || 0);
    const passedCount = results.filter(result => result.status === "ACCEPTED").length;
    const finishedCount = results.filter(result => result.finished).length;

    list.replaceChildren();

    results.forEach((result, index) => {
        const item = document.createElement("div");
        const passed = result.status === "ACCEPTED";
        const stateClass = !result.finished ? "running" : passed ? "passed" : "failed";

        item.className =
            `test-case ${index === activeIndex ? "active" : ""} ${stateClass}`;

        const mark = document.createElement("span");
        mark.textContent = !result.finished ? "…" : passed ? "✔" : "✖";
        item.append(mark, document.createTextNode(` テスト #${index + 1}`));

        item.addEventListener("click", () => {
            list.dataset.activeIndex = String(index);
            title.textContent = `テスト #${index + 1}`;
            status.textContent = result.statusLabel || "";
            output.textContent = result.stdout || result.message || "出力はありません。";
        });

        list.appendChild(item);
    });

    score.textContent = `${passedCount}/${results.length}`;
    status.textContent =
        finishedCount === results.length ? "完了" : `${finishedCount}/${results.length} 完了`;

    title.textContent = `# tests ${results.length}`;
    output.textContent =
        `# tests ${results.length}\n` +
        `# pass ${passedCount}\n` +
        `# fail ${results.length - passedCount}\n>`;
}


/* ==========================
   問題番号切り替え
========================== */

function selectProblem(number) {

    document.querySelectorAll(".question-nav")
        .forEach(button => {
            button.classList.remove("active");
        });

    document.querySelectorAll(".question-nav")[number - 1]
        .classList.add("active");

    document.getElementById("resultProblemTitle")
        .textContent = "問題" + number;

    document.getElementById("resultProblemText")
        .textContent = "問題" + number + "の問題文を表示します。";

}


/* ==========================
   大会終了判定
========================== */

async function checkContestStatus() {

    try {

        const response = await fetch("/api/contest/status");

        if (!response.ok) return;

        const data = await response.json();

        if (data.finished === true) {

            switchScreen("resultScreen");

        }

    } catch (error) {

        console.log("大会状態の取得に失敗しました。");

    }

}


// 5秒ごとに大会状態を確認
setInterval(checkContestStatus, 5000);
