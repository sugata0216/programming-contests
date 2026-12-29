document.addEventListener("DOMContentLoaded", function () {

    // ==========================
    // 大会のURLのコピー
    // ==========================

    const copyResult = document.getElementById("copyResult");

    document.getElementById("copyUrlButton").addEventListener("click", async function () {
        try {
            await navigator.clipboard.writeText(document.getElementById("contestUrl").textContent);
            copyResult.textContent = "コピーしました";
        } catch (e) {
            copyResult.textContent = "コピーできませんでした";
        }
    });

    // ==========================
    // 公開・開始の確認ポップアップ
    // ==========================

    const modal = document.getElementById("confirmModal");

    // 公開も開始もできない状態の大会では、ポップアップがない
    if (!modal) return;

    const confirmButton = document.getElementById("confirmButton");

    function closeModal() {
        modal.classList.remove("active");
    }

    document.getElementById("openModal").addEventListener("click", function () {
        modal.classList.add("active");
    });

    document.getElementById("closeModal").addEventListener("click", closeModal);

    // 背景をクリックした場合も閉じる
    modal.addEventListener("click", function (event) {
        if (event.target === modal) {
            closeModal();
        }
    });

    // Escキーで閉じる
    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape") {
            closeModal();
        }
    });

    // 二度押しで2回送らないようにする
    document.getElementById("confirmForm").addEventListener("submit", function () {
        confirmButton.disabled = true;
    });

    // ブラウザの「戻る」で戻ったときに、もう一度押せるようにする
    window.addEventListener("pageshow", function () {
        confirmButton.disabled = false;
    });
});
