document.addEventListener("DOMContentLoaded", () => {
    const tabs = Array.from(document.querySelectorAll(".status-tab[data-tab]"));
    const panels = Array.from(document.querySelectorAll(".tab-panel[data-panel]"));

    function activateTab(targetTab) {
        tabs.forEach((tab) => {
            const isSelected = tab.dataset.tab === targetTab;
            tab.classList.toggle("is-active", isSelected);
            tab.setAttribute("aria-selected", String(isSelected));
        });

        panels.forEach((panel) => {
            const isMatch = panel.dataset.panel === targetTab;
            panel.classList.toggle("is-hidden", !isMatch);
        });
    }

    tabs.forEach((tab) => {
        tab.addEventListener("click", () => {
            activateTab(tab.dataset.tab);
        });
    });

    // 結果の送信は取り消せず、作成者にメールが届くので、送信する前に確認する
    document.querySelectorAll(".send-result-form").forEach((form) => {
        form.addEventListener("submit", (event) => {
            const message = `このリクエストの${form.dataset.count}問の結果を送信します。送信すると判断を変えられなくなり、作成者にメールが届きます。送信しますか？`;
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        });
    });

    const initialTab = tabs.find((tab) => tab.classList.contains("is-active"));
    activateTab(initialTab ? initialTab.dataset.tab : "APPROVED");
});