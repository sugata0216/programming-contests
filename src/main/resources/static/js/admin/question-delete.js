// 問題の削除は画面から元に戻せないので、送信する前に確認する。問題一覧と問題詳細で使う
document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll(".delete-form").forEach((form) => {
        form.addEventListener("submit", (event) => {
            const message = `「${form.dataset.name}」を削除します。削除した問題は元に戻せません。削除しますか？`;
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        });
    });
});
