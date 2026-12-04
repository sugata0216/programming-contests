// メールアドレス登録フォームの入力チェックと送信
// ・不備があればエラーを表示して送信を止める
// ・問題なければページ遷移せず、送信成功メッセージを表示する
(function () {
  'use strict';

  var form = document.querySelector('.register__form');
  var emailInput = document.getElementById('email');
  var submitButton = form ? form.querySelector('.register__submit') : null;
  var errorBox = document.getElementById('register-error');
  var successBox = document.getElementById('register-success');

  if (!form || !emailInput || !submitButton || !errorBox || !successBox) {
    return;
  }

  // 「@の前後に文字があり、ドメインに . を含む」形式か(ルール変更時はここだけ直す)
  var EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  var SUBMIT_LABEL = submitButton.textContent;

  // 認証メールを送信する。成功で resolve、失敗で reject する Promise を返す。
  // ★ 仮実装: バックエンド連携時は、ここを fetch などの実際の送信処理に置き換える。
  //   例) return fetch('/auth/register', { method: 'POST', body: new FormData(form) })
  //         .then(function (res) { if (!res.ok) { throw new Error(); } });
  function sendVerificationMail(email) {
    return new Promise(function (resolve) {
      window.setTimeout(resolve, 500); // 通信している雰囲気を出すための待ち時間
    });
  }

  // 問題があればエラーメッセージを返す。問題がなければ null
  function findError() {
    var email = emailInput.value.trim();

    if (email === '') {
      return 'メールアドレスを入力してください';
    }
    // ブラウザ標準の形式チェック + ドメインに . を含むかの確認
    if (emailInput.validity.typeMismatch || !EMAIL_PATTERN.test(email)) {
      return 'メールアドレスの形式が正しくありません';
    }
    return null;
  }

  function showError(message) {
    clearMessages();
    emailInput.setAttribute('aria-invalid', 'true');
    errorBox.textContent = message;
    errorBox.hidden = false;
    emailInput.focus();
  }

  function showSuccess(email) {
    clearMessages();
    // textContent を使うので、入力されたアドレスがHTMLとして解釈されることはない
    successBox.textContent =
      email + ' 宛に認証メールを送信しました。\nメールを確認してください。';
    successBox.hidden = false;
  }

  // エラー表示・成功表示をまとめて消す
  function clearMessages() {
    emailInput.removeAttribute('aria-invalid');
    errorBox.textContent = '';
    errorBox.hidden = true;
    successBox.textContent = '';
    successBox.hidden = true;
  }

  function setSending(isSending) {
    submitButton.disabled = isSending;
    submitButton.textContent = isSending ? '送信中...' : SUBMIT_LABEL;
  }

  form.addEventListener('submit', function (event) {
    // ページ遷移(フォームの標準送信)は常に止める
    event.preventDefault();

    var message = findError();
    if (message) {
      showError(message);
      return;
    }

    var email = emailInput.value.trim();
    clearMessages();
    setSending(true); // 二重送信を防ぐ

    sendVerificationMail(email)
      .then(function () {
        showSuccess(email);
      })
      .catch(function () {
        showError('送信に失敗しました。時間をおいて再度お試しください');
      })
      .then(function () {
        setSending(false);
      });
  });

  // 入力し直したらエラー・成功表示を消す
  emailInput.addEventListener('input', clearMessages);
})();