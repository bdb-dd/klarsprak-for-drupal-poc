# Plain Language Module - Deployment Improvements Plan

## Current Issues Identified

### 1. CKEditor 5 Plugin Loading Issues
- **Problem**: `plugincollection-plugin-not-found` error with `{"plugin":null}`
- **Root Causes**:
  - JavaScript aggregation breaking plugin references
  - Plugin not properly available in global namespace when CKEditor initializes
  - Incorrect dependencies in libraries.yml

### 2. SSH Port Configuration
- **Problem**: Scripts using default SSH port instead of 65002
- **Impact**: All remote operations fail without correct port

### 3. Backend Port Configuration  
- **Problem**: Backend configured for port 8080 instead of 8081
- **Impact**: Local development conflicts with other services

## Required Improvements for Main Deployment

### 1. Update Plugin JavaScript (plainlanguageplugin.js)
**From**: Simple IIFE pattern
**To**: UMD pattern with CKEditor5 detection and multiple namespace registration

Key changes:
- Add UMD wrapper for better compatibility
- Wait for CKEditor5 to be available before registering
- Register in multiple namespaces: `window.PlainLanguage`, `window.plainlanguage.PlainLanguage`, `window.CKEditor5.plainlanguage.PlainLanguage`
- Add console logging for debugging

### 2. Update Libraries Configuration (plain_language.libraries.yml)
**Changes needed**:
```yaml
ckeditor5_plugin:
  version: 1.x
  js:
    js/ckeditor5_plugins/plainlanguage/src/plainlanguageplugin.js: 
      attributes: 
        defer: false  # Changed from true
      preprocess: false  # Add this to prevent aggregation
  css:
    theme:
      css/plain-language-sidebar.css: {}
  dependencies:
    - core/ckeditor5  # Simplified dependency
    - core/drupal
    - core/drupalSettings
```

### 3. Update Module File (plain_language.module)
Add debugging hooks:
- `hook_page_attachments()` to ensure settings are available
- `hook_library_info_alter()` to ensure proper dependencies
- `hook_js_settings_alter()` to provide plugin path

### 4. Update Backend Configuration
- Default port should be 8081 in all examples
- Update docker-compose.yml
- Update .env.example
- Update all documentation

### 5. Fix All Script SSH Connections
Update all scripts to use:
```bash
SSH_PORT="65002"
SSH_CMD="ssh -p $SSH_PORT"
```

## Files to Update in Main Deployment

### Priority 1 - Core Functionality
1. `drupal/modules/custom/plain_language/js/ckeditor5_plugins/plainlanguage/src/plainlanguageplugin.js` - Use UMD pattern
2. `drupal/modules/custom/plain_language/plain_language.libraries.yml` - Add preprocess: false
3. `drupal/modules/custom/plain_language/plain_language.module` - Add debugging hooks

### Priority 2 - Configuration
1. `backend/.env.example` - Update default port to 8081
2. `backend/docker-compose.yml` - Update port mapping to 8081:8081
3. `drupal/scripts/deploy-script.sh` - Update backend URL default to port 8081

### Priority 3 - Scripts
1. All scripts in `drupal/scripts/` - Add SSH port 65002

## Deployment Process

### Step 1: Clean Removal
```bash
cd drupal/scripts
bash clean-remove-module.sh
```

### Step 2: Update Module Files
Apply all improvements listed above to the source files

### Step 3: Fresh Deploy
```bash
bash deploy-script.sh /path/to/drupal http://localhost:8081/api/v2
```

### Step 4: Configuration
1. Clear all caches
2. Disable JS aggregation temporarily for testing
3. Add Plain Language button to CKEditor toolbar
4. Test functionality

### Step 5: Verification
1. Check browser console for "Plain Language plugin registered successfully"
2. Verify `window.plainlanguage.PlainLanguage` exists
3. Test button functionality
4. Check sidebar appears and connects to backend

## Testing Checklist

- [ ] Module installs without errors
- [ ] No PHP errors in logs
- [ ] CKEditor loads without JavaScript errors
- [ ] Plain Language button appears in toolbar
- [ ] Button click opens sidebar
- [ ] Sidebar connects to backend (port 8081)
- [ ] Analysis results display correctly
- [ ] Module uninstalls cleanly

## Known Issues & Solutions

| Issue | Solution |
|-------|----------|
| `plugincollection-plugin-not-found` | Disable JS aggregation, use UMD pattern |
| SSH connection refused | Use port 65002 |
| Backend connection failed | Ensure using port 8081 |
| Button not visible | Manually add to text format configuration |
| Sidebar doesn't appear | Check browser console for JS errors |

## Next Steps

1. Implement all improvements in source files
2. Test locally with test-plugin-registration.html
3. Deploy to staging environment
4. Verify all functionality
5. Document any additional issues found