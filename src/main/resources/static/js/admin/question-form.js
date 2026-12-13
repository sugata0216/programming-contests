
document.addEventListener("DOMContentLoaded", function () {

    // ==========================
    // 難易度選択
    // ==========================

    const difficultyOptions =
        document.querySelectorAll(".difficulty-option");

    difficultyOptions.forEach(function (option) {

        option.addEventListener("click", function () {

            difficultyOptions.forEach(function (item) {
                item.classList.remove("selected");
            });

            option.classList.add("selected");

        });

    });


    // ==========================
    // 入力例・出力例の追加と削除
    // ==========================

    const exampleList = document.getElementById("exampleList");
    const addExample = document.getElementById("addExample");
    const exampleCount = document.getElementById("exampleCount");

    function updateExampleCount() {

        const items = exampleList.querySelectorAll(".example-item");

        exampleCount.textContent = "全" + items.length + "件";

        items.forEach(function (item, index) {

            item.querySelector(".item-heading strong").textContent =
                "例" + (index + 1);

            const labels = item.querySelectorAll("label");

            labels[0].textContent = "入力例" + (index + 1);
            labels[1].textContent = "出力例" + (index + 1);

        });

    }

    addExample.addEventListener("click", function () {

        const number = exampleList.querySelectorAll(".example-item").length + 1;

        const item = document.createElement("div");
        item.className = "example-item";

        item.innerHTML = `
            <div class="item-heading">
                <strong>例${number}</strong>
                <button type="button" class="delete-button">削除</button>
            </div>

            <div class="example-fields">
                <div class="form-group">
                    <label>入力例${number}</label>
                    <textarea class="example-textarea"></textarea>
                </div>

                <div class="form-group">
                    <label>出力例${number}</label>
                    <textarea class="example-textarea"></textarea>
                </div>
            </div>
        `;

        exampleList.appendChild(item);
        updateExampleCount();

    });

    exampleList.addEventListener("click", function (event) {

        if (!event.target.classList.contains("delete-button")) return;

        const items = exampleList.querySelectorAll(".example-item");

        if (items.length <= 2) {
            alert("入力例・出力例は最低2つ必要です。");
            return;
        }

        event.target.closest(".example-item").remove();
        updateExampleCount();

    });


    // ==========================
    // テストケースの追加と削除
    // ==========================

    const testList = document.getElementById("testList");
    const addTest = document.getElementById("addTest");
    const testCount = document.getElementById("testCount");

    function updateTestCount() {

        const items = testList.querySelectorAll(".test-item");

        testCount.textContent = "全" + items.length + "件";

        items.forEach(function (item, index) {

            item.querySelector(".item-heading strong").textContent =
                "テストケース" + (index + 1);

        });

    }

    addTest.addEventListener("click", function () {

        const number = testList.querySelectorAll(".test-item").length + 1;

        const item = document.createElement("div");
        item.className = "test-item";

        item.innerHTML = `
            <div class="item-heading">
                <strong>テストケース${number}</strong>
                <button type="button" class="delete-button">削除</button>
            </div>

            <div class="example-fields">
                <div class="form-group">
                    <label>標準入力</label>
                    <textarea class="example-textarea"></textarea>
                </div>

                <div class="form-group">
                    <label>期待出力</label>
                    <textarea class="example-textarea"></textarea>
                </div>
            </div>
        `;

        testList.appendChild(item);
        updateTestCount();

    });

    testList.addEventListener("click", function (event) {

        if (!event.target.classList.contains("delete-button")) return;

        const items = testList.querySelectorAll(".test-item");

        if (items.length <= 2) {
            alert("テストケースは最低2つ必要です。");
            return;
        }

        event.target.closest(".test-item").remove();
        updateTestCount();

    });


    // ==========================
    // 画像アップロード
    // ==========================

    const imageUpload = document.getElementById("imageUpload");
    const imageInput = document.getElementById("imageInput");
    const selectImage = document.getElementById("selectImage");
    const uploadMessage = document.getElementById("uploadMessage");
    const imagePreview = document.getElementById("imagePreview");
    const previewImage = document.getElementById("previewImage");
    const removeImage = document.getElementById("removeImage");

    let imageUrl = null;

    selectImage.addEventListener("click", function () {
        imageInput.click();
    });

    imageInput.addEventListener("change", function () {
        if (imageInput.files.length > 0) {
            showImage(imageInput.files[0]);
        }
    });

    function showImage(file) {

        if (!file.type.startsWith("image/")) {
            alert("画像ファイルを選択してください。");
            return;
        }

        if (imageUrl) {
            URL.revokeObjectURL(imageUrl);
        }

        imageUrl = URL.createObjectURL(file);

        previewImage.src = imageUrl;
        uploadMessage.hidden = true;
        imagePreview.hidden = false;

    }

    imageUpload.addEventListener("dragover", function (event) {
        event.preventDefault();
        imageUpload.classList.add("dragover");
    });

    imageUpload.addEventListener("dragleave", function () {
        imageUpload.classList.remove("dragover");
    });

    imageUpload.addEventListener("drop", function (event) {

        event.preventDefault();
        imageUpload.classList.remove("dragover");

        const file = event.dataTransfer.files[0];

        if (file) {
            showImage(file);
            imageInput.files = event.dataTransfer.files;
        }

    });

    removeImage.addEventListener("click", function () {

        if (imageUrl) {
            URL.revokeObjectURL(imageUrl);
            imageUrl = null;
        }

        previewImage.src = "";
        imageInput.value = "";

        imagePreview.hidden = true;
        uploadMessage.hidden = false;

    });


    // ==========================
    // 試し実行
    // ==========================

    const runButton = document.getElementById("runButton");

    runButton.addEventListener("click", function () {

        const language = document.getElementById("languageSelect").value;
        const code = document.getElementById("sampleCode").value;

        if (!code.trim()) {
            alert("模範解答のコードを入力してください。");
            return;
        }

        // ここにSpring Boot側のコード実行APIを接続する
        alert(language + " のコード実行APIはまだ接続されていません。");

    });


    // ==========================
    // 保存
    // ==========================

    const saveButton = document.getElementById("saveButton");

    saveButton.addEventListener("click", function () {

        // ここにSpring Boot側への保存処理を接続する
        alert("保存処理はまだ接続されていません。");

    });

});
