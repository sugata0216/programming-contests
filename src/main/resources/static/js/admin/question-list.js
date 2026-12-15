document.addEventListener("DOMContentLoaded", () => {
    const tabs = Array.from(document.querySelectorAll(".status-tab[data-tab]"));
    const panels = Array.from(document.querySelectorAll(".tab-panel[data-panel]"));
    const pendingRows = Array.from(document.querySelectorAll('.tab-panel[data-panel="PENDING"] tbody tr'));

    const APPROVED_DISABLED_TEXT =
        "許可した問題は、入力できません。判定内容を変更する場合は状態を切り替え、必要な修正理由や案内文を記載してください。";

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

    function applyJudgeRowUI(row, state, { isBlurEvent = false } = {}) {
        const badge = row.querySelector(".decision-badge");
        const textarea = row.querySelector(".reason-textarea");
        const button = row.querySelector(".judge-button");
        const placeholderText = textarea ? (textarea.dataset.placeholderText ?? "") : "";

        row.dataset.judgeState = state;

        if (state === "APPROVED") {
            if (textarea && !textarea.disabled) {
                const isPlaceholder = textarea.dataset.isPlaceholder === "true";
                textarea.dataset.savedInput = isPlaceholder ? "" : textarea.value;
            }
            if (badge) {
                badge.textContent = "許可";
                badge.classList.remove("decision-badge--returned", "decision-badge--unjudged");
                badge.classList.add("decision-badge--approved");
            }
            if (textarea) {
                textarea.value = APPROVED_DISABLED_TEXT;
                textarea.disabled = true;
                textarea.dataset.isPlaceholder = "false";
                textarea.classList.remove("has-input", "is-placeholder");
            }
            if (button) {
                button.textContent = "✓許可済み";
                button.classList.remove("judge-button--approve", "judge-button--reject");
                button.classList.add("judge-button--done");
            }
            return;
        }

        if (textarea && textarea.disabled) {
            textarea.disabled = false;
            const restored = textarea.dataset.savedInput ?? "";
            if (restored.trim().length > 0) {
                textarea.value = restored;
                textarea.dataset.isPlaceholder = "false";
            } else if (placeholderText.length > 0) {
                textarea.value = placeholderText;
                textarea.dataset.isPlaceholder = "true";
            } else {
                textarea.value = "";
                textarea.dataset.isPlaceholder = "false";
            }
        }

        if (state === "REJECTED") {
            if (badge) {
                badge.textContent = "差し戻し";
                badge.classList.remove("decision-badge--approved", "decision-badge--unjudged");
                badge.classList.add("decision-badge--returned");
            }
            if (textarea) {
                textarea.dataset.isPlaceholder = "false";
                textarea.classList.remove("is-placeholder");
                textarea.classList.add("has-input");
            }
            if (button) {
                button.textContent = "拒否済み";
                button.classList.remove("judge-button--approve", "judge-button--done");
                button.classList.add("judge-button--reject");
            }
            return;
        }

        // UNJUDGED（未判定）
        if (badge) {
            badge.textContent = "未判定";
            badge.classList.remove("decision-badge--approved", "decision-badge--returned");
            badge.classList.add("decision-badge--unjudged");
        }
        if (textarea) {
            if (
                textarea.dataset.isPlaceholder !== "true" &&
                textarea.value.trim().length === 0 &&
                isBlurEvent &&
                placeholderText.length > 0
            ) {
                textarea.value = placeholderText;
                textarea.dataset.isPlaceholder = "true";
            }
            const isPlaceholder = textarea.dataset.isPlaceholder === "true";
            textarea.classList.toggle("is-placeholder", isPlaceholder);
            textarea.classList.remove("has-input");
        }
        if (button) {
            button.textContent = "許可する";
            button.classList.remove("judge-button--reject", "judge-button--done");
            button.classList.add("judge-button--approve");
        }
    }

    function syncRowFromInput(row, { isBlurEvent = false } = {}) {
        const currentState = row.dataset.judgeState || "UNJUDGED";
        if (currentState === "APPROVED") {
            applyJudgeRowUI(row, "APPROVED");
            return;
        }

        const textarea = row.querySelector(".reason-textarea");
        if (!textarea) {
            applyJudgeRowUI(row, "UNJUDGED", { isBlurEvent });
            return;
        }

        const isPlaceholder = textarea.dataset.isPlaceholder === "true";
        const hasText = !isPlaceholder && textarea.value.trim().length > 0;

        if (hasText) {
            applyJudgeRowUI(row, "REJECTED");
        } else {
            applyJudgeRowUI(row, "UNJUDGED", { isBlurEvent });
        }
    }

    tabs.forEach((tab) => {
        tab.addEventListener("click", () => {
            activateTab(tab.dataset.tab);
        });
    });

    pendingRows.forEach((row) => {
        const textarea = row.querySelector(".reason-textarea");
        const button = row.querySelector(".judge-button");

        if (textarea && !textarea.disabled) {
            const initialValue = textarea.value.trim();
            if (initialValue.length > 0 && initialValue !== APPROVED_DISABLED_TEXT) {
                textarea.dataset.placeholderText = textarea.value;
                textarea.dataset.isPlaceholder = "true";
            } else {
                textarea.dataset.placeholderText = "";
                textarea.dataset.isPlaceholder = "false";
            }
            textarea.dataset.savedInput = "";
        }

        syncRowFromInput(row);

        if (textarea) {
            textarea.addEventListener("focus", () => {
                if (row.dataset.judgeState === "APPROVED" || textarea.disabled) {
                    return;
                }
                if (textarea.dataset.isPlaceholder === "true") {
                    textarea.value = "";
                    textarea.dataset.isPlaceholder = "false";
                    textarea.classList.remove("is-placeholder");
                }
            });

            textarea.addEventListener("input", () => {
                if (row.dataset.judgeState === "APPROVED" || textarea.disabled) {
                    return;
                }
                if (textarea.dataset.isPlaceholder === "true") {
                    const placeholderText = textarea.dataset.placeholderText ?? "";
                    if (textarea.value.startsWith(placeholderText)) {
                        textarea.value = textarea.value.slice(placeholderText.length);
                    }
                    textarea.dataset.isPlaceholder = "false";
                }
                textarea.dataset.savedInput = textarea.value;
                syncRowFromInput(row);
            });

            textarea.addEventListener("blur", () => {
                if (row.dataset.judgeState === "APPROVED" || textarea.disabled) {
                    return;
                }
                syncRowFromInput(row, { isBlurEvent: true });
            });
        }

        if (button) {
            button.addEventListener("click", () => {
                const currentState = row.dataset.judgeState || "UNJUDGED";

                // 拒否済みボタンは押しても「許可済み」にしない
                if (currentState === "REJECTED") {
                    return;
                }

                // 許可済みボタンを押したら「許可する」に戻す
                if (currentState === "APPROVED") {
                    const savedText = (textarea?.dataset.savedInput ?? "").trim();
                    applyJudgeRowUI(row, savedText.length > 0 ? "REJECTED" : "UNJUDGED");
                    return;
                }

                // 未判定（「許可する」）ボタンを押したら「許可済み」にする
                applyJudgeRowUI(row, "APPROVED");
            });
        }
    });

    const initialTab = tabs.find((tab) => tab.classList.contains("is-active"));
    activateTab(initialTab ? initialTab.dataset.tab : "APPROVED");
});