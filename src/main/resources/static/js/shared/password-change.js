// パスワード欄の「目のアイコン」: 押すと表示/非表示(password <-> text)を切り替える
// 入力チェックや送信の処理はここでは行わない
(function () {
  'use strict';

  var LABEL_SHOW = 'パスワードを表示';
  var LABEL_HIDE = 'パスワードを隠す';

  var buttons = document.querySelectorAll('.password-change__toggle');

  buttons.forEach(function (button) {
    // ボタンの aria-controls に書かれた id の入力欄を切り替え対象にする
    var input = document.getElementById(button.getAttribute('aria-controls'));
    var icon = button.querySelector('.password-change__toggle-icon');

    if (!input) {
      return;
    }

    button.addEventListener('click', function () {
      var willShow = input.type === 'password';

      input.type = willShow ? 'text' : 'password';
      button.setAttribute('aria-label', willShow ? LABEL_HIDE : LABEL_SHOW);

      // 表示中用の画像が指定されていれば差し替える(指定がなければそのまま)
      if (icon && icon.dataset.iconVisible && icon.dataset.iconHidden) {
        icon.src = willShow ? icon.dataset.iconVisible : icon.dataset.iconHidden;
      }
    });
  });
})();