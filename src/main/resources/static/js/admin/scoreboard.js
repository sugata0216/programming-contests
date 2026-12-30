// スコアボードの自動更新。
// 残り時間は1秒ごとに減らし、5秒おきに API から最新の値を受け取って、残り時間・更新の状態・順位表を差し替える。
// 結果が公開済みになったら順位はもう変わらないので、問い合わせをやめる。
document.addEventListener("DOMContentLoaded", function () {

    const POLL_INTERVAL_MS = 5000;
    const TIMEOUT_MS = 10000;
    const ENDING_SECONDS = 300;

    const board = document.querySelector(".scoreboard");
    const remainingTime = document.getElementById("remainingTime");
    const statusArea = document.getElementById("scoreboardStatus");
    const statusLabel = statusArea.querySelector(".scoreboard__status-label");
    const statusText = statusArea.querySelector(".scoreboard__status-text");
    const rows = document.getElementById("rankingRows");
    const rowTemplate = document.getElementById("rankingRow");
    const emptyTemplate = document.getElementById("emptyRow");
    const note = document.getElementById("resultNote");

    let endsAt;
    let shownRankings = null;

    setRemaining(Number(remainingTime.dataset.seconds));
    setInterval(showRemaining, 1000);
    if (board.dataset.resultPublished !== "true") {
        setTimeout(poll, POLL_INTERVAL_MS);
    }

    async function poll() {
        try {
            const response = await fetch(board.dataset.apiUrl, {signal: AbortSignal.timeout(TIMEOUT_MS)});
            // ログインが切れたか、大会を見られなくなった。続けても成功しない
            if ([401, 403, 404].includes(response.status)) {
                showStatus(false, "自動更新停止中", "画面を再読み込みしてください。");
                return;
            }
            if (!response.ok) {
                throw new Error("status " + response.status);
            }
            const scoreboard = await response.json();
            show(scoreboard);
            if (scoreboard.resultPublished) {
                return;
            }
        } catch (e) {
            setText(statusText, "最新の順位を取得できませんでした。自動で再試行しています。");
        }
        setTimeout(poll, POLL_INTERVAL_MS);
    }

    function show(scoreboard) {
        setRemaining(scoreboard.remainingSeconds);
        showStatus(scoreboard.autoUpdating, scoreboard.statusLabel, scoreboard.statusText);
        note.hidden = scoreboard.resultPublished;

        const rankings = JSON.stringify(scoreboard.rankings);
        if (rankings !== shownRankings) {
            shownRankings = rankings;
            rows.replaceChildren(...(scoreboard.rankings.length === 0
                ? [emptyTemplate.content.cloneNode(true)]
                : scoreboard.rankings.map(createRow)));
        }
    }

    function showStatus(active, label, text) {
        statusArea.classList.toggle("scoreboard__status--active", active);
        statusArea.classList.toggle("scoreboard__status--stopped", !active);
        setText(statusLabel, label);
        setText(statusText, text);
    }

    function createRow(ranking) {
        const row = rowTemplate.content.cloneNode(true);
        if (ranking.rank <= 3) {
            row.querySelector("tr").classList.add("scoreboard__row--" + ranking.rank);
        }
        row.querySelector(".scoreboard__rank").textContent = ranking.rank;
        row.querySelector("[data-user-name]").textContent = ranking.userName;
        row.querySelector("[data-score]").textContent = ranking.scoreText;
        if (!ranking.crown) {
            row.querySelector(".scoreboard__crown").remove();
        }
        return row;
    }

    // 読み上げソフトが同じ文言を何度も読まないように、変わったときだけ書き換える
    function setText(element, text) {
        if (element.textContent !== text) {
            element.textContent = text;
        }
    }

    // PC の時計のずれに左右されないように、受け取った残り秒数から終わりの時点を決める
    function setRemaining(seconds) {
        endsAt = performance.now() + seconds * 1000;
        showRemaining();
    }

    function showRemaining() {
        const seconds = Math.max(0, Math.round((endsAt - performance.now()) / 1000));
        setText(remainingTime, [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60]
            .map(function (value) {
                return String(value).padStart(2, "0");
            }).join(":"));
        remainingTime.classList.toggle("scoreboard__remaining-time--ending", seconds <= ENDING_SECONDS);
    }
});
