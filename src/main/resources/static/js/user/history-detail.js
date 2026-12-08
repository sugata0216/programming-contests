
const questions = {
    1: {
        title: "問1：数の組み合わせ",
        description: "複数の整数が与えられます。その中から異なる2つの数字を選び、合計が指定された目標値と一致する組み合わせの数を求めてください。"
    },
    2: {
        title: "問2：文字列の処理",
        description: "与えられた文字列を読み込み、指定された条件に従って文字列を加工してください。"
    },
    3: {
        title: "問3：配列の操作",
        description: "複数の整数が格納された配列を操作してください。"
    },
    4: {
        title: "問4：条件分岐",
        description: "入力された数値に応じて適切な条件分岐を実装してください。"
    },
    5: {
        title: "問5：繰り返し処理",
        description: "指定された回数だけ処理を繰り返してください。"
    },
    6: {
        title: "問6：関数の利用",
        description: "指定された処理を関数として実装してください。"
    },
    7: {
        title: "問7：文字列の検索",
        description: "与えられた文字列の中から指定された文字列を検索してください。"
    },
    8: {
        title: "問8：最大値の求め方",
        description: "複数の整数の中から最大値を求めてください。"
    }
};

// ポップアップを開く
window.openQuestion = function(number) {

    const question = questions[number];

    if (!question) {
        return;
    }

    document.getElementById("modalTitle").textContent =
        question.title;

    document.getElementById("modalDescription").textContent =
        question.description;

    document.getElementById("questionModal").classList.add("show");
};

// ポップアップを閉じる
window.closeQuestion = function() {
    document.getElementById("questionModal").classList.remove("show");
};

// 画面読み込み後の処理
document.addEventListener("DOMContentLoaded", function() {

    const modal = document.getElementById("questionModal");

    // 背景をクリックしたら閉じる
    modal.addEventListener("click", function(event) {
        if (event.target === modal) {
            closeQuestion();
        }
    });

    // Escapeキーで閉じる
    document.addEventListener("keydown", function(event) {
        if (event.key === "Escape") {
            closeQuestion();
        }
    });

});
