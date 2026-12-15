document.addEventListener("DOMContentLoaded", function () {

    const modal = document.getElementById("publishModal");
    const openButtons = document.querySelectorAll(".openPublishModal");
    const closeButton = document.getElementById("closePublishModal");

    // 必要な要素が存在しない場合は処理を終了
    if (!modal || !closeButton) {
        return;
    }

    // 公開ボタンを押したとき
    openButtons.forEach(function (button) {
        button.addEventListener("click", function () {
            modal.classList.add("active");
        });
    });

    // ポップアップを閉じる
    function closeModal() {
        modal.classList.remove("active");
    }

    // キャンセルボタン
    closeButton.addEventListener("click", closeModal);

    // 背景部分をクリックしたとき
    modal.addEventListener("click", function (event) {
        if (event.target === modal) {
            closeModal();
        }
    });

    // Escキーを押したとき
    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape") {
            closeModal();
        }
    });
});
