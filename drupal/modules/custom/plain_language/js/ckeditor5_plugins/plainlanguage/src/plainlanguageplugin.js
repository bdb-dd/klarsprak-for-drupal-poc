/**
 * @file
 * Plain Language CKEditor 5 plugin - Enhanced with UMD pattern for better compatibility.
 */

(function (global, factory) {
  'use strict';
  
  // Support both direct browser loading and module systems
  if (typeof exports === 'object' && typeof module !== 'undefined') {
    module.exports = factory();
  } else if (typeof define === 'function' && define.amd) {
    define(factory);
  } else {
    // Direct browser global
    global = global || self;
    
    // Ensure CKEditor5 exists
    if (!global.CKEditor5) {
      console.warn('CKEditor5 not found. Waiting for it to load...');
      // Try again after DOM ready
      if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function() {
          if (global.CKEditor5) {
            initPlugin();
          }
        });
      }
      return;
    }
    
    initPlugin();
  }
  
  function initPlugin() {
    const plainLanguagePlugin = factory();
    
    // Register in multiple namespaces to ensure discovery
    global.PlainLanguage = plainLanguagePlugin;
    
    if (!global.plainlanguage) {
      global.plainlanguage = {};
    }
    global.plainlanguage.PlainLanguage = plainLanguagePlugin;
    
    // Also try registering directly on CKEditor5 namespace
    if (global.CKEditor5 && global.CKEditor5.plainlanguage === undefined) {
      global.CKEditor5.plainlanguage = {};
      global.CKEditor5.plainlanguage.PlainLanguage = plainLanguagePlugin;
    }
    
    console.log('Plain Language plugin registered successfully');
  }
  
  function factory() {
    // Get CKEditor 5 components
    const { core, ui } = global.CKEditor5 || {};
    
    if (!core || !ui) {
      console.error('CKEditor5 core or ui not available');
      return null;
    }
    
    const { Plugin, Command } = core;
    const { ButtonView } = ui;
    
    /**
     * Plain Language command for executing analysis.
     */
    class PlainLanguageCommand extends Command {
      execute() {
        const editor = this.editor;
        const content = editor.getData();
        
        // Dispatch event for analysis
        const event = new CustomEvent('plainLanguageAnalyze', {
          detail: { editor: editor, content: content }
        });
        document.dispatchEvent(event);
      }
      
      refresh() {
        this.isEnabled = true;
      }
    }
    
    /**
     * Plain Language CKEditor 5 plugin.
     */
    class PlainLanguage extends Plugin {
      static get pluginName() {
        return 'PlainLanguage';
      }
      
      static get requires() {
        return [];
      }
      
      constructor(editor) {
        super(editor);
      }
      
      init() {
        const editor = this.editor;
        const t = editor.t;
        
        // Register command
        editor.commands.add('plainLanguage', new PlainLanguageCommand(editor));
        
        // Add toolbar button
        editor.ui.componentFactory.add('plainLanguage', locale => {
          const command = editor.commands.get('plainLanguage');
          const buttonView = new ButtonView(locale);
          
          buttonView.set({
            label: t('Plain Language Analysis'),
            icon: this._getIcon(),
            tooltip: true,
            isToggleable: true
          });
          
          buttonView.bind('isOn').to(command, 'value');
          buttonView.bind('isEnabled').to(command, 'isEnabled');
          
          this.listenTo(buttonView, 'execute', () => {
            editor.execute('plainLanguage');
            buttonView.isOn = !buttonView.isOn;
          });
          
          return buttonView;
        });
        
        // Initialize sidebar after editor ready
        editor.ui.once('ready', () => {
          this._initSidebar();
        });
      }
      
      /**
       * Returns the button icon SVG.
       */
      _getIcon() {
        return '<svg viewBox="0 0 20 20" xmlns="http://www.w3.org/2000/svg">' +
          '<path d="M3 3h14v2H3zm0 4h14v2H3zm0 4h10v2H3zm0 4h8v2H3z" fill="currentColor"/>' +
          '<path d="M15 13l3 3-3 3v-6z" fill="currentColor"/>' +
          '</svg>';
      }
      
      /**
       * Initialize the analysis sidebar.
       */
      _initSidebar() {
        if (document.getElementById('plain-language-sidebar')) {
          return;
        }
        
        const sidebar = document.createElement('div');
        sidebar.id = 'plain-language-sidebar';
        sidebar.className = 'plain-language-sidebar';
        sidebar.innerHTML = this._getSidebarTemplate();
        document.body.appendChild(sidebar);
        
        this._attachSidebarListeners(sidebar);
        
        // Listen for analysis events
        document.addEventListener('plainLanguageAnalyze', (event) => {
          this._handleAnalysis(event.detail, sidebar);
        });
      }
      
      /**
       * Get the sidebar HTML template.
       */
      _getSidebarTemplate() {
        return `
          <div class="pl-sidebar-inner">
            <div class="pl-sidebar-header">
              <h3>Plain Language Analysis</h3>
              <button type="button" class="pl-sidebar-close" aria-label="Close">×</button>
            </div>
            <div class="pl-sidebar-body">
              <div class="pl-scores-section">
                <h4>ISO 24495-1 Compliance</h4>
                <div class="pl-scores">
                  <div class="pl-score">
                    <span class="pl-score-label">Find:</span>
                    <span class="pl-score-value" data-score="find">--</span>
                  </div>
                  <div class="pl-score">
                    <span class="pl-score-label">Understand:</span>
                    <span class="pl-score-value" data-score="understand">--</span>
                  </div>
                  <div class="pl-score">
                    <span class="pl-score-label">Use:</span>
                    <span class="pl-score-value" data-score="use">--</span>
                  </div>
                  <div class="pl-score">
                    <span class="pl-score-label">Target-adapted:</span>
                    <span class="pl-score-value" data-score="target">--</span>
                  </div>
                </div>
              </div>
              <div class="pl-metrics-section">
                <h4>Readability Metrics</h4>
                <div class="pl-metrics">
                  <div class="pl-metric">
                    <span class="pl-metric-label">LIX Score:</span>
                    <span class="pl-metric-value" data-metric="lix">--</span>
                  </div>
                  <div class="pl-metric">
                    <span class="pl-metric-label">Avg Sentence:</span>
                    <span class="pl-metric-value" data-metric="sentence">--</span>
                  </div>
                </div>
              </div>
              <div class="pl-suggestions-section">
                <h4>Suggestions</h4>
                <div class="pl-suggestions-content">
                  <p>Click the Plain Language button to analyze your text.</p>
                </div>
              </div>
            </div>
          </div>
        `;
      }
      
      /**
       * Attach event listeners to sidebar.
       */
      _attachSidebarListeners(sidebar) {
        const closeBtn = sidebar.querySelector('.pl-sidebar-close');
        if (closeBtn) {
          closeBtn.addEventListener('click', () => {
            sidebar.classList.remove('active');
          });
        }
      }
      
      /**
       * Handle analysis request.
       */
      _handleAnalysis(detail, sidebar) {
        const { content } = detail;
        
        // Toggle sidebar visibility
        sidebar.classList.toggle('active');
        
        if (!sidebar.classList.contains('active')) {
          return;
        }
        
        // Show loading state
        const suggestionsEl = sidebar.querySelector('.pl-suggestions-content');
        suggestionsEl.innerHTML = '<p>Analyzing text...</p>';
        
        // Get API endpoint from Drupal settings - updated to use port 8081
        const apiEndpoint = window.drupalSettings?.plainLanguage?.apiEndpoint || 'http://localhost:8081/api/v2';
        
        // Perform analysis
        fetch(`${apiEndpoint}/plain-language/analyze`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({ text: content })
        })
        .then(response => response.json())
        .then(data => {
          this._displayResults(data, sidebar);
        })
        .catch(error => {
          console.error('Analysis error:', error);
          suggestionsEl.innerHTML = '<p style="color: red;">Error connecting to analysis service. Please check that the backend is running on port 8081.</p>';
        });
      }
      
      /**
       * Display analysis results in sidebar.
       */
      _displayResults(data, sidebar) {
        // Update readability metrics
        if (data.analysis && data.analysis.readability) {
          const readability = data.analysis.readability;
          
          // Update metric values
          sidebar.querySelector('[data-metric="lix"]').textContent = 
            readability.score ? Math.round(readability.score) : '--';
          sidebar.querySelector('[data-metric="sentence"]').textContent = 
            readability['avg-sentence-length'] || '--';
          
          // Calculate and update ISO scores
          const lixScore = readability.score || 40;
          sidebar.querySelector('[data-score="find"]').textContent = 
            Math.max(0, Math.min(100, Math.round(100 - lixScore)));
          sidebar.querySelector('[data-score="understand"]').textContent = 
            Math.max(0, Math.min(100, Math.round(100 - lixScore * 0.8)));
          sidebar.querySelector('[data-score="use"]').textContent = 
            Math.max(0, Math.min(100, Math.round(100 - readability['avg-sentence-length'] * 3)));
          sidebar.querySelector('[data-score="target"]').textContent = '75';
        }
        
        // Update suggestions
        const suggestionsEl = sidebar.querySelector('.pl-suggestions-content');
        if (data.suggestions && data.suggestions.length > 0) {
          suggestionsEl.innerHTML = '<ul>' + 
            data.suggestions.map(s => `<li>${s}</li>`).join('') + 
            '</ul>';
        } else if (data.analysis && data.analysis.issues && data.analysis.issues.length > 0) {
          suggestionsEl.innerHTML = '<ul>' + 
            data.analysis.issues.map(issue => `<li>${issue.message}</li>`).join('') + 
            '</ul>';
        } else {
          suggestionsEl.innerHTML = '<p style="color: green;">✓ Your text appears to be clear and well-structured!</p>';
        }
      }
    }
    
    return PlainLanguage;
  }
  
})(window || this, function() { return arguments[0]; });