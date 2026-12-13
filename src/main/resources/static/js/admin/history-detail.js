document.addEventListener("DOMContentLoaded", function () {

    const modal = document.getElementById("publishModal");
    const openButtons = document.querySelectorAll(".openPublishModal");
    const closeButton = document.getElementById("closePublishModal");
    const confirmButton = document.getElementById("confirmPublish");

    // 必要な要素が存在しない場合は処理を終了
    if (!modal || !closeButton || !confirmButton) {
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

    // 結果公開を確定したとき
    confirmButton.addEventListener("click", function () {

        // ここにSpring Bootの結果公開処理を接続する

    });

});
