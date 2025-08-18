#!/bin/bash

# Quick fix script for CKEditor plugin error
# Run this on the server to fix the annotation syntax error

echo "======================================"
echo "CKEditor Plugin Error Fix"
echo "======================================"
echo ""

# Module path - adjust if needed
MODULE_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language"

if [ ! -d "$MODULE_PATH" ]; then
    echo "Error: Module directory not found at $MODULE_PATH"
    echo "Please provide the correct path as an argument: $0 /path/to/module"
    exit 1
fi

echo "1. Fixing PHP annotation syntax..."
PHP_FILE="$MODULE_PATH/src/Plugin/CKEditor5Plugin/PlainLanguage.php"

if [ -f "$PHP_FILE" ]; then
    echo "   Backing up original file..."
    cp "$PHP_FILE" "${PHP_FILE}.backup"
    
    echo "   Applying fix..."
    cat > "$PHP_FILE" << 'EOF'
<?php

namespace Drupal\plain_language\Plugin\CKEditor5Plugin;

use Drupal\ckeditor5\Plugin\CKEditor5PluginDefault;
use Drupal\ckeditor5\Plugin\CKEditor5PluginConfigurableInterface;
use Drupal\ckeditor5\Plugin\CKEditor5PluginConfigurableTrait;
use Drupal\Core\Form\FormStateInterface;
use Drupal\editor\EditorInterface;

/**
 * CKEditor 5 Plain Language plugin.
 *
 * @CKEditor5Plugin(
 *   id = "plain_language_plainlanguage",
 *   ckeditor5 = @CKEditor5AspectsOfCKEditor5Plugin(
 *     plugins = {"plainlanguage.PlainLanguage"}
 *   ),
 *   drupal = @DrupalAspectsOfCKEditor5Plugin(
 *     label = @Translation("Plain Language"),
 *     description = @Translation("Provides plain language analysis in CKEditor 5"),
 *     library = "plain_language/ckeditor5_plugin",
 *     elements = false,
 *     toolbar_items = {
 *       "plainLanguage": @Translation("Plain Language")
 *     }
 *   )
 * )
 */
class PlainLanguage extends CKEditor5PluginDefault implements CKEditor5PluginConfigurableInterface {

  use CKEditor5PluginConfigurableTrait;

  public function defaultConfiguration() {
    return [
      'enabled' => TRUE,
      'real_time' => FALSE,
    ];
  }

  public function buildConfigurationForm(array $form, FormStateInterface $form_state) {
    $form['enabled'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable Plain Language Analysis'),
      '#default_value' => $this->configuration['enabled'],
    ];

    $form['real_time'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable Real-time Analysis'),
      '#default_value' => $this->configuration['real_time'],
      '#states' => [
        'visible' => [
          ':input[name="enabled"]' => ['checked' => TRUE],
        ],
      ],
    ];

    return $form;
  }

  public function validateConfigurationForm(array &$form, FormStateInterface $form_state) {
  }

  public function submitConfigurationForm(array &$form, FormStateInterface $form_state) {
    $this->configuration['enabled'] = $form_state->getValue('enabled');
    $this->configuration['real_time'] = $form_state->getValue('real_time');
  }

}
EOF
    echo "   ✓ PHP file fixed"
else
    echo "   ✗ PHP file not found at $PHP_FILE"
fi

echo ""
echo "2. Fixing plain_language.ckeditor5.yml..."
YAML_FILE="$MODULE_PATH/plain_language.ckeditor5.yml"
if [ -f "$YAML_FILE" ]; then
    echo "   Backing up original file..."
    cp "$YAML_FILE" "${YAML_FILE}.backup"
    
    echo "   Applying fix..."
    cat > "$YAML_FILE" << 'EOF'
plain_language_plainlanguage:
  ckeditor5:
    plugins:
      - plainlanguage.PlainLanguage
  drupal:
    label: "Plain Language Analysis"
    library: plain_language/ckeditor5_plugin
    admin_library: ckeditor5/internal.admin
    toolbar_items:
      plainLanguage:
        label: "Plain Language"
    elements:
      - <span class="plain-language-highlight">
      - <span class="plain-language-suggestion">
EOF
    echo "   ✓ YAML file fixed"
else
    echo "   Creating plain_language.ckeditor5.yml..."
    cat > "$YAML_FILE" << 'EOF'
plain_language_plainlanguage:
  ckeditor5:
    plugins:
      - plainlanguage.PlainLanguage
  drupal:
    label: "Plain Language Analysis"
    library: plain_language/ckeditor5_plugin
    admin_library: ckeditor5/internal.admin
    toolbar_items:
      plainLanguage:
        label: "Plain Language"
    elements:
      - <span class="plain-language-highlight">
      - <span class="plain-language-suggestion">
EOF
    echo "   ✓ YAML file created"
fi

echo ""
echo "3. Ensuring plain_language.module exists..."
if [ ! -f "$MODULE_PATH/plain_language.module" ]; then
    echo "   Creating plain_language.module..."
    cat > "$MODULE_PATH/plain_language.module" << 'EOF'
<?php

/**
 * @file
 * Main module file for Plain Language module.
 */

use Drupal\Core\Routing\RouteMatchInterface;

/**
 * Implements hook_help().
 */
function plain_language_help($route_name, RouteMatchInterface $route_match) {
  switch ($route_name) {
    case 'help.page.plain_language':
      $output = '';
      $output .= '<h3>' . t('About') . '</h3>';
      $output .= '<p>' . t('The Plain Language module provides text analysis and improvement tools.') . '</p>';
      return $output;
  }
}
EOF
    echo "   ✓ plain_language.module created"
else
    echo "   ✓ plain_language.module already exists"
fi

echo ""
echo "4. Ensuring JavaScript entry point exists..."
JS_INDEX="$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src/index.js"
if [ ! -f "$JS_INDEX" ]; then
    echo "   Creating index.js..."
    mkdir -p "$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src"
    cat > "$JS_INDEX" << 'EOF'
/**
 * @file
 * Main entry point for the Plain Language CKEditor 5 plugin.
 */

import PlainLanguagePlugin from './plainlanguageenhanced';

export default {
  PlainLanguage: PlainLanguagePlugin
};
EOF
    echo "   ✓ index.js created"
else
    echo "   ✓ index.js already exists"
fi

echo ""
echo "5. Clearing Drupal cache..."
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html
if [ -f "./vendor/bin/drush" ]; then
    ./vendor/bin/drush cr 2>/dev/null && echo "   ✓ Cache cleared" || echo "   ✗ Cache clear failed"
    
    # Also clear compiled files
    echo "   Clearing compiled JS/CSS..."
    rm -rf sites/default/files/js/* 2>/dev/null
    rm -rf sites/default/files/css/* 2>/dev/null
    echo "   ✓ Compiled files cleared"
else
    echo "   ⚠ Drush not available - please clear cache manually"
fi

echo ""
echo "======================================"
echo "Fix Applied!"
echo "======================================"
echo ""
echo "Next steps:"
echo "1. Test by editing a node: /node/1/edit"
echo "2. Check if CKEditor loads without errors"
echo "3. Look for the Plain Language button in the toolbar"
echo ""
echo "If the button is not visible:"
echo "  - Go to: /admin/config/content/formats"
echo "  - Edit your text format (e.g., 'Full HTML')"
echo "  - Add 'Plain Language' button to the toolbar"
echo "  - Save the configuration"
echo ""
echo "If there are still errors:"
echo "  - Check browser console (F12) for JavaScript errors"
echo "  - Check Drupal logs at: /admin/reports/dblog"
echo ""