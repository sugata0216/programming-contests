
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

require.config({
    paths: {
        vs: "https://cdnjs.cloudflare.com/ajax/libs/monaco-editor/0.52.2/min/vs"
    }
});

require(["vs/editor/editor.main"], function () {

    // 画面①：編集可能
    editor1 = monaco.editor.create(
        document.getElementById("editor1"),
        {
            value: defaultCode,
            language: "python",
            theme: "vs-dark",
            automaticLayout: true,
            fontSize: 14,
            minimap: {
                enabled: false
            },
            scrollBeyondLastLine: false
        }
    );


    // 画面②：閲覧専用
    editor2 = monaco.editor.create(
        document.getElementById("editor2"),
        {
            value: defaultCode,
            language: "python",
            theme: "vs-dark",
            automaticLayout: true,
            fontSize: 16,

            // 編集不可
            readOnly: true,

            // コードを表示
            minimap: {
                enabled: false
            },

            scrollBeyondLastLine: false,
            lineNumbers: "on",
            wordWrap: "off"
        }
    );

    // 初期表示後にサイズ調整
    setTimeout(() => {

        if (editor1) editor1.layout();
        if (editor2) editor2.layout();

    }, 200);

});


/* ==========================
   プログラミング言語変更
========================== */

document.getElementById("language1").addEventListener("change", function () {

    if (!editor1) return;

    const language = this.value;

    monaco.editor.setModelLanguage(
        editor1.getModel(),
        language
    );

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

function runTest() {

    const output = document.getElementById("testOutputText");

    output.textContent =
`# tests 7
# pass 7
# fail 0
>
テストが完了しました。`;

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
