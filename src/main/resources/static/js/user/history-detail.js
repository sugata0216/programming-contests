// ポップアップを開く（タイトルと問題文は、押したボタンの data 属性から受け取る）
function openQuestion(title, description) {
    document.getElementById("modalTitle").textContent = title;
    document.getElementById("modalDescription").textContent = description;
    document.getElementById("questionModal").classList.add("show");
}

// ポップアップを閉じる
function closeQuestion() {
    document.getElementById("questionModal").classList.remove("show");
}

// 画面読み込み後の処理
document.addEventListener("DOMContentLoaded", function() {

    const modal = document.getElementById("questionModal");

    // 「問題を確認」ボタンを押したら開く
    document.querySelectorAll(".question-link").forEach(function(button) {
        button.addEventListener("click", function() {
            openQuestion(button.dataset.title, button.dataset.description);
        });
    });

    // 「閉じる」ボタンで閉じる
    document.getElementById("modalClose").addEventListener("click", closeQuestion);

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