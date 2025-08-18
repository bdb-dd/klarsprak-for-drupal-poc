#!/bin/bash

# Complete removal of Plain Language module for clean installation testing
# This script removes ALL traces of the module from both local and remote

echo "======================================"
echo "Plain Language Module - Complete Removal"
echo "======================================"
echo ""

# Configuration
REMOTE_USER="u274214963"
REMOTE_HOST="drupal-test.digdir.cloud"
REMOTE_PORT="65002"
REMOTE_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html"
LOCAL_MODULE_PATH="../modules/custom/plain_language"
SSH_CMD="ssh -p $REMOTE_PORT"

echo "⚠️  WARNING: This will completely remove the Plain Language module from REMOTE server!"
echo "This includes:"
echo "  - All module files from remote server (local source preserved)"
echo "  - Database configuration"
echo "  - Text format button configurations"
echo "  - Cache entries"
echo ""
read -p "Are you sure you want to continue? (yes/no): " confirm

if [ "$confirm" != "yes" ]; then
    echo "Aborted."
    exit 0
fi

echo ""
echo "1. Uninstalling module from Drupal (if installed)..."
$SSH_CMD $REMOTE_USER@$REMOTE_HOST << 'ENDSSH'
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html

# Check if module is installed
if ./vendor/bin/drush pm:list --type=module --status=enabled | grep -q plain_language; then
    echo "   Module is installed, uninstalling..."
    ./vendor/bin/drush pm:uninstall plain_language -y 2>/dev/null
    echo "   ✓ Module uninstalled from Drupal"
else
    echo "   Module not currently installed"
fi

# Clear all caches
./vendor/bin/drush cr 2>/dev/null
echo "   ✓ Cache cleared"
ENDSSH

echo ""
echo "2. Removing module files from remote server..."
$SSH_CMD $REMOTE_USER@$REMOTE_HOST << 'ENDSSH'
MODULE_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language"

if [ -d "$MODULE_PATH" ]; then
    rm -rf "$MODULE_PATH"
    echo "   ✓ Remote module directory removed"
else
    echo "   No remote module directory found"
fi

# Also check and remove from contrib if accidentally placed there
CONTRIB_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/contrib/plain_language"
if [ -d "$CONTRIB_PATH" ]; then
    rm -rf "$CONTRIB_PATH"
    echo "   ✓ Removed from contrib directory"
fi

# Remove any aggregated JS/CSS that might contain module code
rm -rf /home/u274214963/domains/drupal-test.digdir.cloud/public_html/sites/default/files/js/* 2>/dev/null
rm -rf /home/u274214963/domains/drupal-test.digdir.cloud/public_html/sites/default/files/css/* 2>/dev/null
echo "   ✓ Aggregated files cleared"
ENDSSH

echo ""
echo "3. Keeping local module files (source code)..."
if [ -d "$LOCAL_MODULE_PATH" ]; then
    echo "   ✓ Local module directory preserved at: $LOCAL_MODULE_PATH"
    echo "   (Local source files are never deleted - only remote deployment is cleaned)"
else
    echo "   ⚠️  Warning: Local module directory not found at $LOCAL_MODULE_PATH"
    echo "   You may need to restore from version control"
fi

echo ""
echo "4. Removing Plain Language button from text formats..."
$SSH_CMD $REMOTE_USER@$REMOTE_HOST << 'ENDSSH'
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html

# Get all text formats and remove plainLanguage button from toolbar configurations
echo "   Checking text format configurations..."

# Use PHP to get all editor configurations and remove Plain Language button
./vendor/bin/drush ev '
    $configFactory = \Drupal::configFactory();
    $entityTypeManager = \Drupal::entityTypeManager();
    
    // Get all text format editors
    $editors = $entityTypeManager->getStorage("editor")->loadMultiple();
    
    foreach ($editors as $editor) {
        $format_id = $editor->id();
        $settings = $editor->getSettings();
        
        // Check if toolbar has plainLanguage button
        if (isset($settings["toolbar"]["items"]) && in_array("plainLanguage", $settings["toolbar"]["items"])) {
            print "   Found Plain Language button in format: " . $format_id . PHP_EOL;
            
            // Remove plainLanguage from items
            $settings["toolbar"]["items"] = array_values(array_filter(
                $settings["toolbar"]["items"], 
                function($item) { return $item !== "plainLanguage"; }
            ));
            
            // Save the updated configuration
            $editor->setSettings($settings);
            $editor->save();
            print "   ✓ Removed Plain Language button from " . $format_id . PHP_EOL;
        }
    }
    
    // Also remove any plain_language CKEditor plugin configurations
    $config_names = $configFactory->listAll("plain_language");
    foreach ($config_names as $config_name) {
        $configFactory->getEditable($config_name)->delete();
        print "   ✓ Deleted config: " . $config_name . PHP_EOL;
    }
' 2>/dev/null

echo "   ✓ Text format cleanup completed"
ENDSSH

echo ""
echo "5. Cleaning up any remaining configuration..."
$SSH_CMD $REMOTE_USER@$REMOTE_HOST << 'ENDSSH'
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html

# Remove any config entries
./vendor/bin/drush config:delete plain_language.settings -y 2>/dev/null

# Clear cache again to ensure clean state
./vendor/bin/drush cr 2>/dev/null
echo "   ✓ Final cache clear completed"

# Check for any remaining references
echo ""
echo "   Checking for remaining references..."
if grep -r "plain_language\|plainLanguage" sites/default/config 2>/dev/null; then
    echo "   ⚠️  Warning: Found remaining config references"
else
    echo "   ✓ No remaining config references found"
fi
ENDSSH

echo ""
echo "6. Creating verification script..."
cat > verify-removal.sh << 'EOF'
#!/bin/bash

echo "Verifying Plain Language module removal from REMOTE server..."
echo ""

# Note: Local source files are intentionally preserved
echo "Local source: ../modules/custom/plain_language (preserved for development)"

# Check remote
ssh -p 65002 u274214963@drupal-test.digdir.cloud << 'ENDSSH'
if [ -d "/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language" ]; then
    echo "❌ Remote module directory still exists"
else
    echo "✓ Remote module directory removed"
fi

# Check if module is listed in Drupal
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html
if ./vendor/bin/drush pm:list | grep -q plain_language; then
    echo "❌ Module still registered in Drupal"
else
    echo "✓ Module not registered in Drupal"
fi
ENDSSH
EOF
chmod +x verify-removal.sh

echo ""
echo "======================================"
echo "✅ Remote Module Removal Complete!"
echo "======================================"
echo ""
echo "The Plain Language module has been removed from the REMOTE server:"
echo "  ✓ Uninstalled from Drupal"
echo "  ✓ Files removed from remote server"
echo "  ✓ Button removed from text formats"
echo "  ✓ Configuration cleaned up"
echo "  ✓ Caches cleared"
echo ""
echo "Local source files preserved at: $LOCAL_MODULE_PATH"
echo ""
echo "You can verify the removal by running:"
echo "  ./verify-removal.sh"
echo ""
echo "To reinstall from scratch:"
echo "  1. Run: bash deploy-script.sh"
echo "  2. Enable module: drush en plain_language"
echo "  3. Configure text format to include button"
echo "======================================"