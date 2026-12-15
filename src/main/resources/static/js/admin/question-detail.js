document.addEventListener('DOMContentLoaded', () => {
  const SAMPLE_CODES = {
    java: [
      'import java.util.Scanner;',
      '',
      'public class Main {',
      '    public static void main(String[] args) {',
      '        Scanner sc = new Scanner(System.in);',
      '        int n = sc.nextInt();',
      '        int ans = 0;',
      '        for (int i = 2; i <= n; i += 2) {',
      '            ans += i;',
      '        }',
      '        System.out.println(ans);',
      '    }',
      '}'
    ].join('\n')
  };

  const languageSelect = document.getElementById('answerLanguage');
  const editorContainer = document.getElementById('monacoEditorContainer');
  const fallbackTextarea = document.getElementById('answerCodeFallback');
  const trialRunResult = document.getElementById('trialRunResult');

  let monacoEditor = null;

  function initFallbackEditor() {
    editorContainer.classList.add('is-hidden');
    fallbackTextarea.classList.remove('is-hidden');
    fallbackTextarea.value = SAMPLE_CODES[languageSelect.value] || '';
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
          value: SAMPLE_CODES[languageSelect.value] || '',
          language: languageSelect.value,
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
    const lang = languageSelect.value;
    const nextCode = SAMPLE_CODES[lang] || '';

    if (monacoEditor && window.monaco) {
      const model = monacoEditor.getModel();
      if (model) {
        monaco.editor.setModelLanguage(model, lang);
        monacoEditor.setValue(nextCode);
      }
    } else {
      fallbackTextarea.value = nextCode;
    }

    const langLabel = languageSelect.options[languageSelect.selectedIndex].text;
    trialRunResult.textContent = `[${langLabel}] テストケース実行結果:`;
  });

  // 判定エリア（空欄時は「許可する」、文字入力時は「拒否する」）
  const reasonInput = document.getElementById('rejectReasonInput');
  const judgeButton = document.getElementById('judgeActionButton');
  let isApproved = false;

  function updateJudgeButtonState() {
    if (isApproved) {
      judgeButton.textContent = '✓許可済み';
      judgeButton.className = 'judge-action-button judge-action-button--done';
      reasonInput.disabled = true;
      return;
    }

    reasonInput.disabled = false;
    const hasReason = reasonInput.value.trim().length > 0;

    if (hasReason) {
      judgeButton.textContent = '拒否する';
      judgeButton.className = 'judge-action-button judge-action-button--reject';
    } else {
      judgeButton.textContent = '許可する';
      judgeButton.className = 'judge-action-button judge-action-button--approve';
    }
  }

  reasonInput.addEventListener('input', () => {
    if (!isApproved) {
      updateJudgeButtonState();
    }
  });

  judgeButton.addEventListener('click', () => {
    const hasReason = reasonInput.value.trim().length > 0;

    if (hasReason && !isApproved) {
      window.location.href = 'question-list.html';
      return;
    }

    isApproved = !isApproved;
    updateJudgeButtonState();
  });

  updateJudgeButtonState();
});