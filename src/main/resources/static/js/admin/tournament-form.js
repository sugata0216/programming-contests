
document.addEventListener("DOMContentLoaded", function () {

    const problemList = document.getElementById("problemList");
    const addButton = document.getElementById("addProblemButton");

    // 選べる問題（承認済みの問題）。画面の隠れた一覧から読む
    const problems = [...document.querySelectorAll("#questionOptions li")]
        .map(item => ({ id: item.dataset.id, label: item.textContent }));

    let draggedRow = null;

    // ==========================
    // 問題番号の更新
    // ==========================

    function updateQuestionNumbers() {

        const rows = problemList.querySelectorAll(".problem-row");

        rows.forEach((row, index) => {
            row.querySelector(".question-number").textContent = "問" + (index + 1);
        });
    }

    // ==========================
    // 選択済み問題の取得
    // ==========================

    function getSelectedProblems() {

        return [...problemList.querySelectorAll("input[name=questionIds]")]
            .map(input => input.value)
            .filter(value => value.trim() !== "");
    }

    // ==========================
    // プルダウンの更新
    // ==========================

    function updateDropdowns() {

        const selectedProblems = getSelectedProblems();

        problemList.querySelectorAll(".custom-select").forEach(select => {

            const button = select.querySelector(".select-button");
            const optionsArea = select.querySelector(".select-options");
            const questionId = select.querySelector("input[name=questionIds]");

            optionsArea.innerHTML = "";

            problems.forEach(problem => {

                const isSelected = selectedProblems.includes(problem.id);
                const isCurrent = questionId.value === problem.id;

                const option = document.createElement("button");
                option.type = "button";
                option.className = "option-item";

                const name = document.createElement("span");
                name.textContent = problem.label;

                option.appendChild(name);

                if (isSelected && !isCurrent) {

                    option.disabled = true;

                    const selectedLabel = document.createElement("span");
                    selectedLabel.className = "selected-label";
                    selectedLabel.textContent = "選択済み";

                    option.appendChild(selectedLabel);
                }

                option.addEventListener("click", function () {

                    questionId.value = problem.id;
                    button.querySelector(".selected-text").textContent = problem.label;

                    select.classList.remove("open");

                    updateDropdowns();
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

    function createProblemRow(id) {

        const row = document.createElement("div");

        row.className = "problem-row";

        row.innerHTML = `
            <span class="question-number"></span>

            <div class="custom-select">
                <input type="hidden" name="questionIds">
                <button type="button" class="select-button">
                    <span class="selected-text">問題を選択してください</span>
                    <span class="select-arrow">⌄</span>
                </button>
                <div class="select-options"></div>
            </div>

            <button type="button" class="drag-button" title="並べ替え">☰</button>
            <button type="button" class="remove-button" title="削除">×</button>
        `;

        row.querySelector("input[name=questionIds]").value = id;

        if (id !== "") {
            // 選んだあとで、承認を外されたか削除された問題は、選択肢にない
            const problem = problems.find(problem => problem.id === id);
            row.querySelector(".selected-text").textContent =
                problem ? problem.label : "選べない問題です。選び直してください";
        }

        return row;
    }

    // ==========================
    // 問題追加
    // ==========================

    addButton.addEventListener("click", function () {

        const row = createProblemRow("");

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

        if (!draggedRow) return;

        event.preventDefault();

        draggedRow.classList.add("dragging");
    });

    // 行の外へ出ても動かせるように、document で受ける
    document.addEventListener("pointermove", function (event) {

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

        // 問題番号は画面上の順番で振り直す
        updateQuestionNumbers();
    }

    document.addEventListener("pointerup", finishDrag);
    document.addEventListener("pointercancel", finishDrag);

    // ==========================
    // 開催日と開始時刻（date に合わせて送る）
    // ==========================

    const startAt = document.getElementById("startAt");
    const eventDate = document.getElementById("eventDate");
    const startTime = document.getElementById("startTime");
    const timeLimit = document.getElementById("timeLimit");

    [eventDate.value, startTime.value = ""] = startAt.value.split("T");

    function updateStartAt() {
        // 片方だけの入力は、形式の誤りとしてサーバーが断る
        startAt.value = eventDate.value || startTime.value
            ? eventDate.value + "T" + startTime.value
            : "";
    }

    // ==========================
    // スコアボード停止
    // ==========================

    const toggle = document.getElementById("scoreboardToggle");
    const toggleLabel = document.getElementById("toggleLabel");
    const freezeMinutes = document.getElementById("freezeMinutes");
    const freezeTime = document.getElementById("freezeTime");

    function updateFreeze() {

        // 無効にした欄は送信されないので、OFF なら「止めない」になる
        freezeMinutes.disabled = !toggle.checked;
        toggleLabel.textContent = toggle.checked ? "更新を止める（ON）" : "更新を止める（OFF）";
        freezeTime.textContent = "";

        const start = new Date(startAt.value);
        const limit = Number(timeLimit.value);
        const minutes = Number(freezeMinutes.value);

        if (!toggle.checked || isNaN(start) || minutes < 1 || minutes >= limit) return;

        const time = new Date(start.getTime() + (limit - minutes) * 60000);

        freezeTime.textContent = "（終了の" + minutes + "分前 "
            + String(time.getHours()).padStart(2, "0") + ":"
            + String(time.getMinutes()).padStart(2, "0") + " から）";
    }

    [eventDate, startTime, timeLimit, toggle, freezeMinutes].forEach(input => {
        input.addEventListener("input", function () {
            updateStartAt();
            updateFreeze();
        });
    });

    // ==========================
    // 送信
    // ==========================

    const submitButton = document.getElementById("submitButton");

    document.getElementById("tournamentForm").addEventListener("submit", function () {
        updateStartAt();

        // 未選択の行が1行だけだと、空文字ではサーバーに「0問」として届くので、空白を送ってエラーにする
        problemList.querySelectorAll("input[name=questionIds]").forEach(input => {
            input.value = input.value || " ";
        });

        submitButton.disabled = true;
    });

    // ブラウザの「戻る」で戻ったときに、もう一度保存できるようにする
    window.addEventListener("pageshow", function () {
        submitButton.disabled = false;
    });

    // ==========================
    // 初期化
    // ==========================

    document.querySelectorAll("#selectedQuestionIds li").forEach(item => {
        problemList.appendChild(createProblemRow(item.textContent.trim()));
    });

    updateQuestionNumbers();
    updateDropdowns();
    updateFreeze();

});
