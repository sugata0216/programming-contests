document.addEventListener('DOMContentLoaded', () => {
  // 言語の名前と Monaco Editor の言語 id。ここにない言語（Java など）は、名前を小文字にすると id になる
  const MONACO_LANGUAGES = { 'C++': 'cpp', 'C#': 'csharp' };

  const languageSelect = document.getElementById('answerLanguage');
  const editorContainer = document.getElementById('monacoEditorContainer');
  const fallbackTextarea = document.getElementById('answerCodeFallback');

  let monacoEditor = null;

  // 選んでいる言語の模範解答（option の data-code）
  function selectedCode() {
    return languageSelect.selectedOptions[0]?.dataset.code || '';
  }

  function selectedMonacoLanguage() {
    const name = languageSelect.selectedOptions[0]?.text.trim() || '';
    return MONACO_LANGUAGES[name] || name.toLowerCase();
  }

  function initFallbackEditor() {
    editorContainer.classList.add('is-hidden');
    fallbackTextarea.classList.remove('is-hidden');
    fallbackTextarea.value = selectedCode();
  }

  function initMonacoEditor() {
    if (typeof window.require !== 'function') {
      initFallbackEditor();
      return;
    }

    window.require.config({
      paths: {
        vs: 'https://cdnjs.cloudflare.com/ajax/libs/monaco-editor/0.52.2/min/vs'
      }
    });

    window.require(
      ['vs/editor/editor.main'],
      () => {
        monaco.editor.defineTheme('fabuilder-black', {
          base: 'vs-dark',
          inherit: true,
          rules: [],
          colors: {
            'editor.background': '#000000'
          }
        });

        monacoEditor = monaco.editor.create(editorContainer, {
          value: selectedCode(),
          language: selectedMonacoLanguage(),
          readOnly: true,
          theme: 'fabuilder-black',
          automaticLayout: true,
          minimap: { enabled: false },
          fontSize: 13,
          scrollBeyondLastLine: false,
          padding: { top: 12, bottom: 12 }
        });
      },
      () => {
        initFallbackEditor();
      }
    );
  }

  initMonacoEditor();

  languageSelect.addEventListener('change', () => {
    if (monacoEditor) {
      monaco.editor.setModelLanguage(monacoEditor.getModel(), selectedMonacoLanguage());
      monacoEditor.setValue(selectedCode());
    } else {
      fallbackTextarea.value = selectedCode();
    }
  });

  // 判定エリア（空欄時は「許可する」、文字入力時は「拒否する」）。判定できない問題では表示されない
  const reasonInput = document.getElementById('rejectReasonInput');
  const judgeButton = document.getElementById('judgeActionButton');
  if (!judgeButton) {
    return;
  }

  function updateJudgeButtonState() {
    const hasReason = reasonInput.value.trim().length > 0;
    judgeButton.textContent = hasReason ? '拒否する' : '許可する';
    judgeButton.value = hasReason ? 'not_approved' : 'approved';
    judgeButton.className = `judge-action-button judge-action-button--${hasReason ? 'reject' : 'approve'}`;
  }

  reasonInput.addEventListener('input', updateJudgeButtonState);
  updateJudgeButtonState();
});
