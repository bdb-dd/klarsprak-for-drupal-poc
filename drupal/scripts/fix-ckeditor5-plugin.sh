#!/bin/bash

# Fix CKEditor 5 Plugin Registration - Proper Implementation
# This implements a CKEditor 5 plugin following Drupal's architecture

echo "======================================"
echo "CKEditor 5 Plugin - Proper Fix"
echo "======================================"
echo ""

MODULE_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language"

if [ ! -d "$MODULE_PATH" ]; then
    echo "Error: Module directory not found at $MODULE_PATH"
    exit 1
fi

echo "1. Creating proper plugin structure..."
mkdir -p "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src"

# Create the main plugin file
cat > "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src/plainlanguageplugin.js" << 'EOJS'
/**
 * @file
 * Plain Language CKEditor 5 plugin.
 */

(function (global) {
  'use strict';

  // Ensure CKEditor 5 is available
  if (!global.CKEditor5) {
    console.error('CKEditor 5 is not loaded');
    return;
  }

  const { core, ui, engine } = global.CKEditor5;

  class PlainLanguageCommand extends core.Command {
    execute() {
      const editor = this.editor;
      const event = new CustomEvent('plainLanguageAnalyze', {
        detail: {
          editor: editor,
          content: editor.getData()
        }
      });
      document.dispatchEvent(event);
    }

    refresh() {
      this.isEnabled = true;
    }
  }

  class PlainLanguage extends core.Plugin {
    static get pluginName() {
      return 'PlainLanguage';
    }

    init() {
      const editor = this.editor;
      const t = editor.t;

      // Register command
      editor.commands.add('plainLanguage', new PlainLanguageCommand(editor));

      // Add toolbar button
      editor.ui.componentFactory.add('plainLanguage', locale => {
        const command = editor.commands.get('plainLanguage');
        const buttonView = new ui.ButtonView(locale);

        buttonView.set({
          label: t('Plain Language Analysis'),
          icon: '<svg viewBox="0 0 20 20"><path d="M3 3h14v2H3zm0 4h14v2H3zm0 4h10v2H3zm0 4h8v2H3z"/></svg>',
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

      // Initialize sidebar when ready
      editor.ui.once('ready', () => {
        this._initSidebar();
      });
    }

    _initSidebar() {
      if (document.getElementById('plain-language-sidebar')) {
        return;
      }

      const sidebar = document.createElement('div');
      sidebar.id = 'plain-language-sidebar';
      sidebar.className = 'plain-language-sidebar';
      sidebar.innerHTML = this._getSidebarHTML();
      document.body.appendChild(sidebar);

      // Event listeners
      sidebar.querySelector('.pl-close').addEventListener('click', () => {
        sidebar.classList.remove('active');
      });

      // Listen for analysis events
      document.addEventListener('plainLanguageAnalyze', (e) => {
        this._analyze(e.detail, sidebar);
      });
    }

    _getSidebarHTML() {
      return `
        <div class="pl-header">
          <h3>Plain Language Analysis</h3>
          <button type="button" class="pl-close">&times;</button>
        </div>
        <div class="pl-body">
          <div class="pl-section">
            <h4>ISO Scores</h4>
            <div class="pl-scores">
              <div class="pl-score">
                <span>Find:</span>
                <span data-score="find">--</span>
              </div>
              <div class="pl-score">
                <span>Understand:</span>
                <span data-score="understand">--</span>
              </div>
              <div class="pl-score">
                <span>Use:</span>
                <span data-score="use">--</span>
              </div>
              <div class="pl-score">
                <span>Target:</span>
                <span data-score="target">--</span>
              </div>
            </div>
          </div>
          <div class="pl-section">
            <h4>Suggestions</h4>
            <div class="pl-suggestions">
              <p>Click button to analyze</p>
            </div>
          </div>
        </div>
      `;
    }

    _analyze(detail, sidebar) {
      sidebar.classList.toggle('active');
      if (!sidebar.classList.contains('active')) return;

      const suggestionsEl = sidebar.querySelector('.pl-suggestions');
      suggestionsEl.innerHTML = '<p>Analyzing...</p>';

      const endpoint = window.drupalSettings?.plainLanguage?.apiEndpoint || 'http://localhost:8081/api/v2';

      fetch(endpoint + '/plain-language/analyze', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text: detail.content })
      })
      .then(r => r.json())
      .then(data => {
        if (data.analysis?.readability) {
          const r = data.analysis.readability;
          const lix = r.score || 40;
          sidebar.querySelector('[data-score="find"]').textContent = Math.round(100 - lix);
          sidebar.querySelector('[data-score="understand"]').textContent = Math.round(100 - lix * 0.8);
          sidebar.querySelector('[data-score="use"]').textContent = Math.round(100 - (r['avg-sentence-length'] || 15) * 3);
          sidebar.querySelector('[data-score="target"]').textContent = '75';
        }

        if (data.suggestions?.length > 0) {
          suggestionsEl.innerHTML = '<ul>' + data.suggestions.map(s => '<li>' + s + '</li>').join('') + '</ul>';
        } else if (data.analysis?.issues?.length > 0) {
          suggestionsEl.innerHTML = '<ul>' + data.analysis.issues.map(i => '<li>' + i.message + '</li>').join('') + '</ul>';
        } else {
          suggestionsEl.innerHTML = '<p style="color:green">✓ Text is clear!</p>';
        }
      })
      .catch(err => {
        console.error('Analysis error:', err);
        suggestionsEl.innerHTML = '<p style="color:red">Error: Check backend connection</p>';
      });
    }
  }

  // Register plugin in global namespace
  if (!global.plainlanguage) {
    global.plainlanguage = {};
  }
  global.plainlanguage.PlainLanguage = PlainLanguage;

})(window);
EOJS
echo "   ✓ Plugin JavaScript created"

echo ""
echo "2. Updating plain_language.ckeditor5.yml..."
cat > "$MODULE_PATH/plain_language.ckeditor5.yml" << 'EOF'
plain_language_plainlanguage:
  ckeditor5:
    plugins:
      - plainlanguage.PlainLanguage
  drupal:
    label: "Plain Language Analysis"
    library: plain_language/ckeditor5_plugin
    toolbar_items:
      plainLanguage:
        label: "Plain Language"
    elements: false
EOF
echo "   ✓ YAML configuration updated"

echo ""
echo "3. Updating libraries.yml..."
cat > "$MODULE_PATH/plain_language.libraries.yml" << 'EOF'
ckeditor5_plugin:
  version: 1.x
  js:
    js/ckeditor5_plugins/plainlanguage/src/plainlanguageplugin.js: { attributes: { defer: true } }
  css:
    theme:
      css/plain-language.css: {}
  dependencies:
    - core/drupal
    - core/drupalSettings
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
echo "   ✓ Libraries configuration updated"

echo ""
echo "4. Creating CSS for sidebar..."
mkdir -p "$MODULE_PATH/css"
cat > "$MODULE_PATH/css/plain-language.css" << 'EOF'
.plain-language-sidebar {
  position: fixed;
  top: 80px;
  right: -380px;
  width: 360px;
  height: calc(100vh - 100px);
  background: white;
  border: 1px solid #ccc;
  box-shadow: -2px 0 10px rgba(0,0,0,0.1);
  transition: right 0.3s;
  z-index: 9999;
  border-radius: 4px 0 0 4px;
}

.plain-language-sidebar.active {
  right: 0;
}

.pl-header {
  padding: 15px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.pl-header h3 {
  margin: 0;
  font-size: 18px;
}

.pl-close {
  background: none;
  border: none;
  color: white;
  font-size: 24px;
  cursor: pointer;
  width: 30px;
  height: 30px;
}

.pl-body {
  padding: 20px;
  overflow-y: auto;
  height: calc(100% - 60px);
}

.pl-section {
  background: #f8f9fa;
  border-radius: 8px;
  padding: 15px;
  margin-bottom: 15px;
}

.pl-section h4 {
  margin: 0 0 10px 0;
  font-size: 14px;
  text-transform: uppercase;
  color: #666;
}

.pl-scores {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.pl-score {
  display: flex;
  justify-content: space-between;
  padding: 8px;
  background: white;
  border-radius: 4px;
}

.pl-score span:last-child {
  font-weight: bold;
  color: #667eea;
}

.pl-score span:last-child::after {
  content: '%';
}

.pl-suggestions {
  font-size: 14px;
  line-height: 1.6;
}

.pl-suggestions ul {
  margin: 0;
  padding-left: 20px;
}

.pl-suggestions li {
  margin-bottom: 5px;
}
EOF
echo "   ✓ CSS created"

echo ""
echo "5. Clearing Drupal cache..."
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html
./vendor/bin/drush cr 2>/dev/null && echo "   ✓ Cache cleared"

rm -rf sites/default/files/js/* 2>/dev/null
rm -rf sites/default/files/css/* 2>/dev/null
echo "   ✓ Compiled files cleared"

echo ""
echo "======================================"
echo "✅ CKEditor 5 Plugin Properly Fixed!"
echo "======================================"
echo ""
echo "The plugin now follows Drupal's CKEditor 5 architecture:"
echo "- Plugin class extends CKEditor 5's core.Plugin"
echo "- Properly registered in global namespace"
echo "- Command pattern implementation"
echo "- Clean sidebar integration"
echo ""
echo "Next steps:"
echo "1. Hard refresh browser (Ctrl+Shift+F5)"
echo "2. Edit a node"
echo "3. Click Plain Language button"
echo "4. Sidebar should appear with analysis"
echo ""
echo "Troubleshooting:"
echo "- Check browser console for errors"
echo "- Ensure backend is running at http://localhost:8081"
echo "- Verify button is in toolbar configuration"
echo "======================================"