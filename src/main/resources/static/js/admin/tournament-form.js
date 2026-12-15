
document.addEventListener("DOMContentLoaded", function () {

    const problemList = document.getElementById("problemList");
    const addButton = document.getElementById("addProblemButton");
    const orderedProblemIds = document.getElementById("orderedProblemIds");

    // 登録済みの問題一覧
    const problems = [
        { id: "even", name: "偶数の合計値の計算", level: "初級" },
        { id: "fizzbuzz", name: "FizzBuzz", level: "初級" },
        { id: "prime", name: "素数判定", level: "中級" },
        { id: "gcd", name: "最大公約数", level: "中級" },
        { id: "fibonacci", name: "フィボナッチ数列", level: "上級" },
        { id: "reverse", name: "文字列の反転", level: "初級" },
        { id: "palindrome", name: "回文の判定", level: "中級" },
        { id: "bubble", name: "バブルソート", level: "上級" },
        { id: "knapsack", name: "ナップサック", level: "超級" },
        { id: "shortest", name: "最短経路問題", level: "超級" }
    ];

    let draggedRow = null;
    let draggedButton = null;

    // ==========================
    // 問題IDの取得・保存
    // ==========================

    function updateOrderedProblems() {

        const selectedIds = [...problemList.querySelectorAll(".select-button")]
            .map(button => button.dataset.value)
            .filter(value => value !== "");

        // 現在の画面上の順番で保存
        orderedProblemIds.value = JSON.stringify(selectedIds);
    }

    // ==========================
    // 問題番号の更新
    // ==========================

    function updateQuestionNumbers() {

        const rows = problemList.querySelectorAll(".problem-row");

        rows.forEach((row, index) => {
            row.querySelector(".question-number").textContent = "問" + (index + 1);
        });

        updateOrderedProblems();
    }

    // ==========================
    // 選択済み問題の取得
    // ==========================

    function getSelectedProblems() {

        return [...problemList.querySelectorAll(".select-button")]
            .map(button => button.dataset.value)
            .filter(value => value !== "");
    }

    // ==========================
    // プルダウンの更新
    // ==========================

    function updateDropdowns() {

        const selectedProblems = getSelectedProblems();

        problemList.querySelectorAll(".custom-select").forEach(select => {

            const button = select.querySelector(".select-button");
            const optionsArea = select.querySelector(".select-options");
            const currentValue = button.dataset.value;

            optionsArea.innerHTML = "";

            problems.forEach(problem => {

                const isSelected = selectedProblems.includes(problem.id);
                const isCurrent = currentValue === problem.id;

                const option = document.createElement("button");
                option.type = "button";
                option.className = "option-item";

                const name = document.createElement("span");
                name.textContent = problem.name + "（" + problem.level + "）";

                option.appendChild(name);

                if (isSelected && !isCurrent) {

                    option.disabled = true;

                    const selectedLabel = document.createElement("span");
                    selectedLabel.className = "selected-label";
                    selectedLabel.textContent = "選択済み";

                    option.appendChild(selectedLabel);
                }

                option.addEventListener("click", function () {

                    button.dataset.value = problem.id;

                    button.querySelector(".selected-text").textContent =
                        problem.name + "（" + problem.level + "）";

                    select.classList.remove("open");

                    updateDropdowns();
                    updateOrderedProblems();
                });

                optionsArea.appendChild(option);
            });
        });
    }

    // ==========================
    // プルダウンの開閉
    // ==========================

    problemList.addEventListener("click", function (event) {

        const selectButton = event.target.closest(".select-button");

        if (selectButton) {

            const currentSelect = selectButton.closest(".custom-select");

            problemList.querySelectorAll(".custom-select").forEach(select => {

                if (select !== currentSelect) {
                    select.classList.remove("open");
                }

            });

            currentSelect.classList.toggle("open");
            return;
        }

        if (!event.target.closest(".custom-select")) {

            problemList.querySelectorAll(".custom-select").forEach(select => {
                select.classList.remove("open");
            });
        }
    });

    // ==========================
    // 問題行の作成
    // ==========================

    function createProblemRow() {

        const row = document.createElement("div");

        row.className = "problem-row";

        row.innerHTML = `
            <span class="question-number"></span>

            <div class="custom-select">
                <button type="button" class="select-button" data-value="">
                    <span class="selected-text">問題を選択してください</span>
                    <span class="select-arrow">⌄</span>
                </button>
                <div class="select-options"></div>
            </div>

            <button type="button" class="drag-button" title="並べ替え">☰</button>
            <button type="button" class="remove-button" title="削除">×</button>
        `;

        return row;
    }

    // ==========================
    // 問題追加
    // ==========================

    addButton.addEventListener("click", function () {

        const row = createProblemRow();

        problemList.appendChild(row);

        updateQuestionNumbers();
        updateDropdowns();
    });

    // ==========================
    // 問題削除
    // ==========================

    problemList.addEventListener("click", function (event) {

        if (event.target.classList.contains("remove-button")) {

            const row = event.target.closest(".problem-row");

            row.remove();

            updateQuestionNumbers();
            updateDropdowns();
        }
    });

    // ==========================
    // 三本線での並べ替え
    // ==========================

    problemList.addEventListener("pointerdown", function (event) {

        const dragButton = event.target.closest(".drag-button");

        if (!dragButton) return;

        draggedRow = dragButton.closest(".problem-row");
        draggedButton = dragButton;

        if (!draggedRow) return;

        event.preventDefault();

        draggedRow.classList.add("dragging");

        dragButton.setPointerCapture(event.pointerId);
    });

    problemList.addEventListener("pointermove", function (event) {

        if (!draggedRow) return;

        const rows = [
            ...problemList.querySelectorAll(".problem-row:not(.dragging)")
        ];

        let targetRow = null;

        for (const row of rows) {

            const rect = row.getBoundingClientRect();
            const middle = rect.top + rect.height / 2;

            if (event.clientY < middle) {
                targetRow = row;
                break;
            }
        }

        problemList.querySelectorAll(".problem-row").forEach(row => {
            row.classList.remove("drag-over");
        });

        if (targetRow) {

            targetRow.classList.add("drag-over");

            const rect = targetRow.getBoundingClientRect();
            const middle = rect.top + rect.height / 2;

            if (event.clientY < middle) {
                problemList.insertBefore(draggedRow, targetRow);
            } else {
                problemList.insertBefore(draggedRow, targetRow.nextElementSibling);
            }

        } else {

            problemList.appendChild(draggedRow);
        }
    });

    // ==========================
    // ドラッグ終了
    // ==========================

    function finishDrag() {

        if (!draggedRow) return;

        draggedRow.classList.remove("dragging");

        problemList.querySelectorAll(".problem-row").forEach(row => {
            row.classList.remove("drag-over");
        });

        draggedRow = null;
        draggedButton = null;

        // 問題番号は画面上の順番で振り直す
        // 問題IDも新しい順番で保存する
        updateQuestionNumbers();
    }

    problemList.addEventListener("pointerup", finishDrag);
    problemList.addEventListener("pointercancel", finishDrag);

    // ==========================
    // 開催日の曜日表示
    // ==========================

    const eventDate = document.getElementById("eventDate");
    const dateWeekday = document.getElementById("dateWeekday");

    function updateWeekday() {

        if (!eventDate.value) {
            dateWeekday.textContent = "";
            return;
        }

        const parts = eventDate.value.split("-");

        const date = new Date(
            Number(parts[0]),
            Number(parts[1]) - 1,
            Number(parts[2])
        );

        const weekdays = [
            "日曜日",
            "月曜日",
            "火曜日",
            "水曜日",
            "木曜日",
            "金曜日",
            "土曜日"
        ];

        dateWeekday.textContent = weekdays[date.getDay()];
    }

    eventDate.addEventListener("change", updateWeekday);

    // ==========================
    // スコアボード停止
    // ==========================

    const toggle = document.getElementById("scoreboardToggle");
    const freezeMinutes = document.getElementById("freezeMinutes");

    toggle.addEventListener("change", function () {
        freezeMinutes.disabled = !toggle.checked;
    });

    // ==========================
    // 初期化
    // ==========================

    updateQuestionNumbers();
    updateDropdowns();
    updateWeekday();

});
