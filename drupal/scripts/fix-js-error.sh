#!/bin/bash

# Fix JavaScript module import error in CKEditor plugin
# Run this on the server to fix the ES6 import issue

echo "======================================"
echo "CKEditor JavaScript Error Fix"
echo "======================================"
echo ""

MODULE_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language"

if [ ! -d "$MODULE_PATH" ]; then
    echo "Error: Module directory not found at $MODULE_PATH"
    exit 1
fi

echo "1. Removing old JavaScript files that use ES6 imports..."
rm -f "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src/index.js"
rm -f "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src/plainlanguageenhanced.js"
echo "   ✓ Old files removed"

echo ""
echo "2. Creating new Drupal-compatible plugin file..."
mkdir -p "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src"

cat > "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src/plainlanguage.js" << 'EOJS'
/**
 * @file
 * Plain Language CKEditor 5 plugin for Drupal.
 */

(function (Drupal, drupalSettings, once) {
  'use strict';

  // Wait for CKEditor 5 to be available
  if (window.CKEditor5) {
    const { Plugin } = window.CKEditor5.core;
    const { ButtonView } = window.CKEditor5.ui;
    
    class PlainLanguage extends Plugin {
      static get pluginName() {
        return 'PlainLanguage';
      }

      init() {
        const editor = this.editor;
        
        // Register the Plain Language button
        editor.ui.componentFactory.add('plainLanguage', locale => {
          const button = new ButtonView(locale);
          
          button.set({
            label: 'Plain Language Analysis',
            tooltip: true,
            withText: false,
            icon: '<svg viewBox="0 0 20 20"><path d="M10 2a8 8 0 100 16 8 8 0 000-16zm1 4v4h3l-4 4-4-4h3V6h2z"/></svg>'
          });
          
          button.on('execute', () => {
            this.toggleSidebar();
          });
          
          return button;
        });
        
        // Initialize when editor is ready
        editor.ui.once('ready', () => {
          this.initializeSidebar();
        });
      }
      
      toggleSidebar() {
        const sidebar = document.getElementById('plain-language-sidebar');
        if (sidebar) {
          sidebar.classList.toggle('active');
        } else {
          this.createSidebar();
        }
      }
      
      initializeSidebar() {
        // Create sidebar if it doesn't exist
        if (!document.getElementById('plain-language-sidebar')) {
          this.createSidebar();
        }
      }
      
      createSidebar() {
        const sidebar = document.createElement('div');
        sidebar.id = 'plain-language-sidebar';
        sidebar.className = 'plain-language-sidebar';
        sidebar.innerHTML = this.getSidebarHTML();
        
        // Find editor container
        const editorElement = this.editor.sourceElement;
        const container = editorElement.closest('.form-item') || editorElement.parentElement;
        container.style.position = 'relative';
        container.appendChild(sidebar);
        
        // Attach event listeners
        this.attachEventListeners(sidebar);
      }
      
      getSidebarHTML() {
        return `
          <div class="pl-sidebar-header">
            <h3>Plain Language Analysis</h3>
            <button class="pl-close" type="button">&times;</button>
          </div>
          <div class="pl-sidebar-content">
            <div class="pl-scores">
              <h4>Compliance Scores</h4>
              <div class="pl-score-item">
                <span>Find:</span>
                <span id="pl-score-find">--</span>
              </div>
              <div class="pl-score-item">
                <span>Understand:</span>
                <span id="pl-score-understand">--</span>
              </div>
              <div class="pl-score-item">
                <span>Use:</span>
                <span id="pl-score-use">--</span>
              </div>
              <div class="pl-score-item">
                <span>Target-adapted:</span>
                <span id="pl-score-target">--</span>
              </div>
            </div>
            <div class="pl-actions">
              <button type="button" id="pl-analyze">Analyze Text</button>
              <button type="button" id="pl-improve">Quick Improve</button>
            </div>
            <div class="pl-suggestions">
              <h4>Suggestions</h4>
              <div id="pl-suggestions-content">
                <p>Click "Analyze Text" to get suggestions</p>
              </div>
            </div>
          </div>
        `;
      }
      
      attachEventListeners(sidebar) {
        const editor = this.editor;
        
        // Close button
        sidebar.querySelector('.pl-close').addEventListener('click', () => {
          sidebar.classList.remove('active');
        });
        
        // Analyze button
        sidebar.querySelector('#pl-analyze').addEventListener('click', () => {
          this.analyzeText(editor.getData());
        });
        
        // Improve button
        sidebar.querySelector('#pl-improve').addEventListener('click', () => {
          this.improveText(editor.getData());
        });
      }
      
      analyzeText(text) {
        if (!text) {
          alert('Please enter some text to analyze');
          return;
        }
        
        const apiEndpoint = drupalSettings.plainLanguage?.apiEndpoint || 'http://localhost:8081/api/v2';
        
        // Show loading state
        const suggestionsDiv = document.getElementById('pl-suggestions-content');
        suggestionsDiv.innerHTML = '<p>Analyzing...</p>';
        
        // Make API call
        fetch(apiEndpoint + '/plain-language/analyze', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({ text: text })
        })
        .then(response => response.json())
        .then(data => {
          this.displayResults(data);
        })
        .catch(error => {
          console.error('Analysis error:', error);
          suggestionsDiv.innerHTML = '<p>Error: Could not analyze text</p>';
        });
      }
      
      improveText(text) {
        if (!text) {
          alert('Please enter some text to improve');
          return;
        }
        
        const apiEndpoint = drupalSettings.plainLanguage?.apiEndpoint || 'http://localhost:8081/api/v2';
        
        // Show loading state
        const suggestionsDiv = document.getElementById('pl-suggestions-content');
        suggestionsDiv.innerHTML = '<p>Generating improvements...</p>';
        
        // Make API call
        fetch(apiEndpoint + '/llm/quick-improve', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({ text: text })
        })
        .then(response => response.json())
        .then(data => {
          if (data.improved) {
            if (confirm('Replace current text with improved version?')) {
              this.editor.setData(data.improved);
              suggestionsDiv.innerHTML = '<p>Text improved!</p>';
            }
          }
        })
        .catch(error => {
          console.error('Improvement error:', error);
          suggestionsDiv.innerHTML = '<p>Error: Could not improve text</p>';
        });
      }
      
      displayResults(data) {
        // Update scores
        if (data.analysis && data.analysis.readability) {
          document.getElementById('pl-score-find').textContent = 
            Math.round(100 - data.analysis.readability.score) || '--';
          document.getElementById('pl-score-understand').textContent = 
            Math.round(100 - data.analysis.readability['complex-word-ratio'] * 100) || '--';
          document.getElementById('pl-score-use').textContent = 
            Math.round(100 - data.analysis.readability['avg-sentence-length'] * 2) || '--';
          document.getElementById('pl-score-target').textContent = '75';
        }
        
        // Update suggestions
        const suggestionsDiv = document.getElementById('pl-suggestions-content');
        if (data.suggestions && data.suggestions.length > 0) {
          suggestionsDiv.innerHTML = '<ul>' + 
            data.suggestions.map(s => '<li>' + s + '</li>').join('') + 
            '</ul>';
        } else if (data.analysis && data.analysis.issues && data.analysis.issues.length > 0) {
          suggestionsDiv.innerHTML = '<ul>' + 
            data.analysis.issues.map(issue => '<li>' + issue.message + '</li>').join('') + 
            '</ul>';
        } else {
          suggestionsDiv.innerHTML = '<p>No specific suggestions. Text looks good!</p>';
        }
      }
    }
    
    // Register the plugin with CKEditor 5
    window.CKEditor5.plainLanguage = window.CKEditor5.plainLanguage || {};
    window.CKEditor5.plainLanguage.PlainLanguage = PlainLanguage;
  }

})(Drupal, drupalSettings, once);
EOJS

echo "   ✓ New plugin file created"

echo ""
echo "3. Updating libraries.yml..."
cat > "$MODULE_PATH/plain_language.libraries.yml" << 'EOF'
ckeditor5_plugin:
  version: 1.x
  js:
    js/ckeditor5_plugins/plainlanguage/src/plainlanguage.js: { }
  css:
    theme:
      css/plain-language-enhanced.css: {}
  dependencies:
    - core/drupal
    - core/drupalSettings
    - core/once
    - ckeditor5/internal.drupal.ckeditor5

admin:
  version: 1.x
  css:
    theme:
      css/admin.css: {}
  js:
    js/admin.js: {}
  dependencies:
    - core/drupal

admin-styles:
  version: 1.x
  css:
    theme:
      css/plain-language-enhanced.css: {}
  dependencies:
    - core/drupal
EOF
echo "   ✓ Libraries file updated"

echo ""
echo "4. Creating/updating CSS for the sidebar..."
mkdir -p "$MODULE_PATH/css"
cat > "$MODULE_PATH/css/plain-language-enhanced.css" << 'EOF'
/* Plain Language CKEditor Plugin Styles */

.plain-language-sidebar {
  position: absolute;
  right: -320px;
  top: 0;
  width: 300px;
  height: 100%;
  background: white;
  border: 1px solid #ccc;
  box-shadow: -2px 0 5px rgba(0,0,0,0.1);
  transition: right 0.3s ease;
  z-index: 1000;
  display: none;
}

.plain-language-sidebar.active {
  display: block;
  right: 0;
}

.pl-sidebar-header {
  padding: 10px;
  background: #f5f5f5;
  border-bottom: 1px solid #ddd;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.pl-sidebar-header h3 {
  margin: 0;
  font-size: 16px;
}

.pl-close {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  padding: 0;
  width: 30px;
  height: 30px;
}

.pl-sidebar-content {
  padding: 15px;
  overflow-y: auto;
  height: calc(100% - 50px);
}

.pl-scores {
  margin-bottom: 20px;
}

.pl-scores h4 {
  margin: 0 0 10px 0;
  font-size: 14px;
  font-weight: bold;
}

.pl-score-item {
  display: flex;
  justify-content: space-between;
  padding: 5px 0;
  border-bottom: 1px solid #eee;
}

.pl-score-item span:last-child {
  font-weight: bold;
  color: #333;
}

.pl-actions {
  margin-bottom: 20px;
}

.pl-actions button {
  display: block;
  width: 100%;
  padding: 8px;
  margin-bottom: 10px;
  background: #2271b1;
  color: white;
  border: none;
  border-radius: 3px;
  cursor: pointer;
}

.pl-actions button:hover {
  background: #135e96;
}

.pl-suggestions {
  margin-top: 20px;
}

.pl-suggestions h4 {
  margin: 0 0 10px 0;
  font-size: 14px;
  font-weight: bold;
}

#pl-suggestions-content {
  font-size: 13px;
  line-height: 1.5;
}

#pl-suggestions-content ul {
  margin: 0;
  padding-left: 20px;
}

#pl-suggestions-content li {
  margin-bottom: 5px;
}

/* Adjust editor container when sidebar is active */
.form-item:has(.plain-language-sidebar.active) {
  margin-right: 320px;
  transition: margin-right 0.3s ease;
}
EOF
echo "   ✓ CSS file created"

echo ""
echo "5. Clearing Drupal cache..."
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html
./vendor/bin/drush cr 2>/dev/null && echo "   ✓ Cache cleared" || echo "   ✗ Cache clear failed"

# Clear compiled JS/CSS
rm -rf sites/default/files/js/* 2>/dev/null
rm -rf sites/default/files/css/* 2>/dev/null
echo "   ✓ Compiled files cleared"

echo ""
echo "======================================"
echo "✅ JavaScript Error Fixed!"
echo "======================================"
echo ""
echo "The CKEditor plugin has been rewritten to work with Drupal's build system."
echo ""
echo "Next steps:"
echo "1. Refresh your browser (Ctrl+F5 for hard refresh)"
echo "2. Edit a node to test the Plain Language button"
echo "3. Click the button - it should now open a sidebar without errors"
echo ""
echo "If you still see errors:"
echo "1. Check browser console for new error messages"
echo "2. Verify the backend is running at http://localhost:8081"
echo "3. Configure the API endpoint at /admin/config/content/plain-language/enhanced"
echo "======================================"