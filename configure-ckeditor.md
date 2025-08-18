# How to Enable the Plain Language Button in CKEditor 5

## Quick Steps:

### 1. Go to Text Formats Configuration
Navigate to: `/admin/config/content/formats`

### 2. Edit Your Text Format
Click "Configure" next to the text format you use (usually "Basic HTML" or "Full HTML")

### 3. Configure CKEditor 5 Toolbar

In the CKEditor 5 configuration section:

1. **Look for "Available buttons"** section
   - You should see a button labeled "Plain Language" in the available buttons list
   - If you don't see it, the module may not be properly enabled

2. **Drag the Plain Language button** to the "Active toolbar"
   - Find the "Plain Language" button in available buttons
   - Drag it to where you want it in the active toolbar
   - Common placement: near other text analysis tools or at the end of the toolbar

3. **Configure Button Group** (optional)
   - You can create a new group for analysis tools
   - Or add it to an existing group like "Tools"

### 4. Save Configuration
- Scroll down and click "Save configuration"
- Clear cache: `drush cr` or via admin UI

### 5. Test the Editor
1. Create or edit content: `/node/add/article` or `/node/1/edit`
2. Look for the Plain Language button in CKEditor toolbar
3. The button icon should appear where you placed it

## Troubleshooting:

### If the button doesn't appear in "Available buttons":

1. **Check module is enabled:**
   ```bash
   cd /path/to/drupal
   ./vendor/bin/drush pm:list | grep plain_language
   ```
   Should show: `plain_language    Enabled`

2. **Check plugin is registered:**
   ```bash
   ./vendor/bin/drush ev "print_r(array_keys(\Drupal::service('plugin.manager.ckeditor5.plugin')->getDefinitions()));" | grep plain
   ```
   Should show: `plain_language_plainlanguage`

3. **Clear all caches:**
   ```bash
   ./vendor/bin/drush cr
   rm -rf sites/default/files/js/*
   rm -rf sites/default/files/css/*
   ```

4. **Check browser console** (F12) for JavaScript errors

### If the button appears but doesn't work:

1. **Check backend connection:**
   - Go to: `/admin/config/content/plain-language/enhanced`
   - Verify backend URL is set (e.g., `http://localhost:8081/api/v2`)
   - Click "Test Connection"

2. **Check permissions:**
   - Go to: `/admin/people/permissions`
   - Ensure your role has:
     - "Use plain language analysis"
     - "Use plain language improvements"

3. **Check JavaScript console** for errors when clicking the button

## What the Button Does:

When working properly, clicking the Plain Language button should:

1. **Open a sidebar** on the right with:
   - ISO compliance scores (Find, Understand, Use, Target-adapted)
   - Readability metrics
   - Suggestions panel

2. **Show a dropdown** for selecting specific improvement modules:
   - Sentence Simplifier
   - Technical Term Explainer
   - Bureaucratic Converter
   - And 21 other specialized modules

3. **Provide Quick Improve** button for instant AI-powered improvements

## Visual Guide:

The Plain Language button typically looks like:
- Icon: 📝 or similar text analysis icon
- Label: "Plain Language" (on hover)
- Position: In your configured toolbar location

## Module Configuration:

To configure which LLM modules are available:
1. Go to: `/admin/config/content/plain-language/enhanced`
2. Check/uncheck the modules you want to enable
3. Save configuration

## Alternative: Check if Button is in Source

Sometimes the button exists but isn't visible. Check the page source:

1. Edit a node
2. View page source (Ctrl+U)
3. Search for "plainLanguage" or "plain_language"
4. If found, the plugin is loaded but may have UI issues

## Direct Test via Browser Console:

Open browser console (F12) and try:
```javascript
// Check if CKEditor is loaded
console.log(typeof CKEDITOR5);

// Check if Plain Language plugin is available
if (window.Drupal && Drupal.CKEditor5Instances) {
  const editor = Object.values(Drupal.CKEditor5Instances)[0];
  console.log(editor.plugins.has('PlainLanguage'));
}
```

If these return undefined or false, the plugin isn't properly loaded.