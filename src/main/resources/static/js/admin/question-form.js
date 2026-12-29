document.addEventListener("DOMContentLoaded", function () {

    // ==========================
    // 難易度選択
    // ==========================

    const difficultyOptions =
        document.querySelectorAll(".difficulty-option");
    const difficultyInput = document.getElementById("difficultyInput");

    difficultyOptions.forEach(function (option) {

        option.addEventListener("click", function () {

            difficultyOptions.forEach(function (item) {
                item.classList.remove("selected");
            });

            option.classList.add("selected");
            difficultyInput.value = option.dataset.id;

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

    function addExampleItem() {

        const number = exampleList.querySelectorAll(".example-item").length + 1;

        const item = document.createElement("div");
        item.className = "example-item";

        item.innerHTML = `
            <input type="hidden" value="true">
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

    }

    addExample.addEventListener("click", addExampleItem);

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

    function addTestItem() {

        const number = testList.querySelectorAll(".test-item").length + 1;

        const item = document.createElement("div");
        item.className = "test-item";

        item.innerHTML = `
            <input type="hidden" value="false">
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

    }

    addTest.addEventListener("click", addTestItem);

    testList.addEventListener("click", function (event) {

        if (!event.target.classList.contains("delete-button")) return;

        const items = testList.querySelectorAll(".test-item");

        if (items.length <= 1) {
            alert("テストケースは最低1つ必要です。");
            return;
        }

        event.target.closest(".test-item").remove();
        updateTestCount();

    });


    // 必要な件数に足りない分は、空の行を出しておく
    while (exampleList.querySelectorAll(".example-item").length < 2) {
        addExampleItem();
    }
    while (testList.querySelectorAll(".test-item").length < 1) {
        addTestItem();
    }
    updateExampleCount();
    updateTestCount();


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

    // サーバーで受け付ける形式と同じ
    const IMAGE_TYPES = ["image/jpeg", "image/png", "image/gif", "image/webp"];
    const IMAGE_MAX_BYTES = 5 * 1024 * 1024;

    let imageUrl = null;

    selectImage.addEventListener("click", function () {
        imageInput.click();
    });

    imageInput.addEventListener("change", function () {
        if (imageInput.files.length > 0) {
            showImage(imageInput.files[0]);
        } else {
            clearImage();
        }
    });

    function showImage(file) {

        if (!IMAGE_TYPES.includes(file.type)) {
            clearImage();
            alert("画像は JPEG、PNG、GIF、WebP のいずれかを選択してください。");
            return;
        }

        if (file.size > IMAGE_MAX_BYTES) {
            clearImage();
            alert("画像は5MB以内にしてください。");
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
            // 画像は1枚なので、複数ドロップされても最初の1枚だけを選ぶ
            const selected = new DataTransfer();
            selected.items.add(file);
            imageInput.files = selected.files;
            showImage(file);
        }

    });

    removeImage.addEventListener("click", clearImage);

    function clearImage() {

        if (imageUrl) {
            URL.revokeObjectURL(imageUrl);
            imageUrl = null;
        }

        previewImage.src = "";
        imageInput.value = "";

        imagePreview.hidden = true;
        uploadMessage.hidden = false;

    }


    // ==========================
    // 保存
    // ==========================

    const saveButton = document.getElementById("saveButton");

    document.getElementById("questionForm").addEventListener("submit", function () {

        // 入力例・出力例、テストケースの順に、画面に並んだとおりの番号を付ける
        document.querySelectorAll("#exampleList .example-item, #testList .test-item").forEach(function (item, index) {

            const textareas = item.querySelectorAll("textarea");

            item.querySelector("input[type=hidden]").name = `testcases[${index}].sample`;
            textareas[0].name = `testcases[${index}].stdin`;
            textareas[1].name = `testcases[${index}].expectedOutput`;

        });

        // 続けて押して二重に登録しないようにする
        saveButton.disabled = true;

    });

    // ブラウザの「戻る」で戻ったときは、また保存できるようにする
    window.addEventListener("pageshow", function () {
        saveButton.disabled = false;
    });

});
