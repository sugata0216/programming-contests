// 状態を選んだら、すぐに絞り込む
document.getElementById("status").addEventListener("change", function () {
    document.getElementById("statusFilter").submit();
});
