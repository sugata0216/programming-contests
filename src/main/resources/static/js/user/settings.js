document.addEventListener("DOMContentLoaded", function () {
    const modal = document.getElementById("logoutModal");
    const openButton = document.getElementById("openLogoutModal");
    const closeButton = document.getElementById("closeLogoutModal");

    function openModal() {
        modal.classList.add("active");
    }

    function closeModal() {
        modal.classList.remove("active");
    }

    openButton.addEventListener("click", openModal);
    closeButton.addEventListener("click", closeModal);

    // 背景部分をクリックしても閉じる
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
});