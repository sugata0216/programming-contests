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

    const initialTab = tabs.find((tab) => tab.classList.contains("is-active"));
    activateTab(initialTab ? initialTab.dataset.tab : "APPROVED");
});