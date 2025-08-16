(function (Drupal, drupalSettings, once) {
  'use strict';

  class PlainLanguagePlugin {
    constructor(editor) {
      this.editor = editor;
      this.debounceTimer = null;
      this.analysisPanel = null;
      this.settings = drupalSettings.plain_language || {};
    }

    init() {
      this.createAnalysisPanel();
      this.attachEventListeners();
      
      if (this.settings.enable_real_time) {
        this.enableRealTimeAnalysis();
      }
    }

    createAnalysisPanel() {
      const editorElement = this.editor.sourceElement;
      const container = editorElement.closest('.form-item');
      
      this.analysisPanel = document.createElement('div');
      this.analysisPanel.className = 'plain-language-analysis-panel';
      this.analysisPanel.style.display = 'none';
      
      container.appendChild(this.analysisPanel);
    }

    attachEventListeners() {
      const toolbar = this.editor.ui.view.toolbar.element;
      
      const analyzeButton = document.createElement('button');
      analyzeButton.className = 'ck-button plain-language-analyze-button';
      analyzeButton.type = 'button';
      analyzeButton.innerHTML = '<span class="ck-button__label">Analyze</span>';
      analyzeButton.title = 'Analyze text for plain language';
      
      analyzeButton.addEventListener('click', () => this.analyzeContent());
      
      toolbar.appendChild(analyzeButton);
    }

    enableRealTimeAnalysis() {
      this.editor.model.document.on('change:data', () => {
        clearTimeout(this.debounceTimer);
        this.debounceTimer = setTimeout(() => {
          this.analyzeContent();
        }, 1000);
      });
    }

    async analyzeContent() {
      const content = this.editor.getData();
      
      if (!content.trim()) {
        this.hideAnalysisPanel();
        return;
      }

      try {
        const response = await fetch('/api/plain-language/analyze', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'X-CSRF-Token': drupalSettings.plain_language.csrf_token || ''
          },
          body: JSON.stringify({ text: this.stripHtml(content) })
        });

        if (!response.ok) {
          throw new Error('Analysis failed');
        }

        const results = await response.json();
        this.displayResults(results);
      } catch (error) {
        console.error('Plain language analysis error:', error);
        this.showError('Analysis failed. Please try again.');
      }
    }

    stripHtml(html) {
      const tmp = document.createElement('div');
      tmp.innerHTML = html;
      return tmp.textContent || tmp.innerText || '';
    }

    displayResults(results) {
      let html = '<div class="plain-language-results">';
      html += '<h4>Plain Language Analysis</h4>';
      
      html += `<div class="readability-score ${this.getScoreClass(results.readability_score)}">`;
      html += `<span class="label">Readability Score:</span> ${results.readability_score}/100`;
      html += '</div>';
      
      if (results.sentence_analysis) {
        html += '<div class="sentence-stats">';
        html += `<span class="label">Sentences:</span> ${results.sentence_analysis.count}<br>`;
        html += `<span class="label">Avg. length:</span> ${results.sentence_analysis.avg_length} words`;
        
        if (results.sentence_analysis.long_sentences.length > 0) {
          html += `<div class="warning">Found ${results.sentence_analysis.long_sentences.length} long sentences</div>`;
        }
        html += '</div>';
      }
      
      if (results.passive_voice && results.passive_voice.found) {
        html += `<div class="passive-voice warning">`;
        html += `Found ${results.passive_voice.count} instances of passive voice`;
        html += '</div>';
      }
      
      if (results.suggestions && results.suggestions.length > 0) {
        html += '<div class="suggestions">';
        html += '<h5>Suggestions:</h5>';
        html += '<ul>';
        results.suggestions.forEach(suggestion => {
          html += `<li class="${suggestion.severity}">${suggestion.message}</li>`;
        });
        html += '</ul>';
        html += '</div>';
      }
      
      html += '</div>';
      
      this.analysisPanel.innerHTML = html;
      this.showAnalysisPanel();
    }

    getScoreClass(score) {
      if (score >= 80) return 'score-good';
      if (score >= 60) return 'score-medium';
      return 'score-poor';
    }

    showAnalysisPanel() {
      this.analysisPanel.style.display = 'block';
    }

    hideAnalysisPanel() {
      this.analysisPanel.style.display = 'none';
    }

    showError(message) {
      this.analysisPanel.innerHTML = `<div class="error-message">${message}</div>`;
      this.showAnalysisPanel();
    }
  }

  Drupal.behaviors.plainLanguageCKEditor5 = {
    attach: function (context, settings) {
      once('plain-language-init', '.ck-editor', context).forEach(function (element) {
        if (element.ckeditorInstance) {
          const plugin = new PlainLanguagePlugin(element.ckeditorInstance);
          plugin.init();
        }
      });
    }
  };

})(Drupal, drupalSettings, once);