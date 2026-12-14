
document.addEventListener("DOMContentLoaded", function () {

    const problemList = document.getElementById("problemList");
    const addButton = document.getElementById("addProblemButton");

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

    // 現在選択されている問題IDを取得
    function getSelectedProblems() {
        return [...problemList.querySelectorAll(".select-button")]
            .map(button => button.dataset.value)
            .filter(value => value !== "");
    }

    // 問題番号を振り直す
    function updateQuestionNumbers() {
        const rows = problemList.querySelectorAll(".problem-row");

        rows.forEach((row, index) => {
            row.querySelector(".question-number").textContent = "問" + (index + 1);
        });
    }

    // プルダウンを更新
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
                });

                optionsArea.appendChild(option);
            });

        });
    }

    // プルダウンを開閉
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

    // 問題行を作成
    function createProblemRow() {

        const row = document.createElement("div");
        row.className = "problem-row";
        row.draggable = true;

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

    // 問題追加
    addButton.addEventListener("click", function () {

        const row = createProblemRow();
        problemList.appendChild(row);

        updateQuestionNumbers();
        updateDropdowns();
    });

    // 問題削除
    problemList.addEventListener("click", function (event) {

        if (event.target.classList.contains("remove-button")) {

            const row = event.target.closest(".problem-row");
            row.remove();

            updateQuestionNumbers();
            updateDropdowns();
        }

    });

    // ドラッグ開始
    problemList.addEventListener("dragstart", function (event) {

        const row = event.target.closest(".problem-row");

        if (!row || !event.target.closest(".drag-button")) {
            event.preventDefault();
            return;
        }

        draggedRow = row;
        row.classList.add("dragging");
        event.dataTransfer.effectAllowed = "move";
    });

    // ドラッグ中
    problemList.addEventListener("dragover", function (event) {

        event.preventDefault();

        const targetRow = event.target.closest(".problem-row");

        if (!draggedRow || !targetRow || draggedRow === targetRow) {
            return;
        }

        const rect = targetRow.getBoundingClientRect();
        const middle = rect.top + rect.height / 2;

        if (event.clientY < middle) {
            problemList.insertBefore(draggedRow, targetRow);
        } else {
            problemList.insertBefore(draggedRow, targetRow.nextSibling);
        }
    });

    // ドラッグ終了
    problemList.addEventListener("dragend", function () {

        if (draggedRow) {
            draggedRow.classList.remove("dragging");
        }

        draggedRow = null;
        updateQuestionNumbers();
    });

    // スコアボード停止
    const toggle = document.getElementById("scoreboardToggle");
    const freezeMinutes = document.getElementById("freezeMinutes");

    toggle.addEventListener("change", function () {
        freezeMinutes.disabled = !toggle.checked;
    });

    // 初期化
    updateQuestionNumbers();
    updateDropdowns();

});

// ==========================
// 問題のドラッグ並べ替え
// ==========================

const problemList = document.querySelector(".problem-list");

if (problemList) {

    let draggedRow = null;

    // 三本線を押したとき
    problemList.addEventListener("pointerdown", function (event) {

        const dragButton = event.target.closest(".drag-button");

        if (!dragButton) return;

        draggedRow = dragButton.closest(".problem-row");

        if (!draggedRow) return;

        event.preventDefault();

        draggedRow.classList.add("dragging");

        dragButton.setPointerCapture(event.pointerId);
    });

    // ドラッグ中
    problemList.addEventListener("pointermove", function (event) {

        if (!draggedRow) return;

        const rows = [...problemList.querySelectorAll(".problem-row:not(.dragging)")];

        let targetRow = null;

        for (const row of rows) {

            const rect = row.getBoundingClientRect();
            const middle = rect.top + rect.height / 2;

            if (event.clientY < middle) {
                targetRow = row;
                break;
            }
        }

        // 入れ替え位置を判定
        problemList.querySelectorAll(".problem-row").forEach(row => {
            row.classList.remove("drag-over");
        });

        if (targetRow) {
            targetRow.classList.add("drag-over");
            problemList.insertBefore(draggedRow, targetRow);
        } else {
            problemList.appendChild(draggedRow);
        }
    });

    // ドラッグ終了
    function finishDrag() {

        if (!draggedRow) return;

        draggedRow.classList.remove("dragging");

        problemList.querySelectorAll(".problem-row").forEach(row => {
            row.classList.remove("drag-over");
        });

        draggedRow = null;
    }

    problemList.addEventListener("pointerup", finishDrag);
    problemList.addEventListener("pointercancel", finishDrag);
}