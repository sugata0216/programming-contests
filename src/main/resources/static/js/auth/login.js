// ログインフォームの入力チェック
// 送信時に未入力・形式不正があればエラーを表示し、送信を止める
(function () {
  'use strict';

  var form = document.querySelector('.login__form');
  var emailInput = document.getElementById('email');
  var passwordInput = document.getElementById('password');
  var errorBox = document.getElementById('login-error');

  if (!form || !emailInput || !passwordInput || !errorBox) {
    return;
  }

  // パスワードのルール: 半角英数字のみ、8文字以上(ルール変更時はここだけ直す)
  var PASSWORD_PATTERN = /^[A-Za-z0-9]{8,}$/;

  // 最初に見つかった問題を { input, message } で返す。問題がなければ null
  function findFirstError() {
    var email = emailInput.value.trim();
    var password = passwordInput.value;

    if (email === '') {
      return { input: emailInput, message: 'メールアドレスを入力してください' };
    }
    // type="email" の形式チェックはブラウザ標準の判定を利用する
    if (emailInput.validity.typeMismatch) {
      return { input: emailInput, message: 'メールアドレスの形式が正しくありません' };
    }
    if (password === '') {
      return { input: passwordInput, message: 'パスワードを入力してください' };
    }
    // 半角英数字のみ、かつ8文字以上
    if (!PASSWORD_PATTERN.test(password)) {
      return { input: passwordInput, message: 'パスワードは半角英数字8文字以上で入力してください' };
    }
    return null;
  }

  function showError(error) {
    clearError();
    error.input.setAttribute('aria-invalid', 'true');
    errorBox.textContent = error.message;
    errorBox.hidden = false;
    error.input.focus();
  }

  function clearError() {
    emailInput.removeAttribute('aria-invalid');
    passwordInput.removeAttribute('aria-invalid');
    errorBox.textContent = '';
    errorBox.hidden = true;
  }

  form.addEventListener('submit', function (event) {
    var error = findFirstError();
    if (error) {
      event.preventDefault(); // 問題があるときは送信しない
      showError(error);
    } else {
      clearError();
    }
  });

  // 入力し直したらエラー表示を消す
  emailInput.addEventListener('input', clearError);
  passwordInput.addEventListener('input', clearError);
})();