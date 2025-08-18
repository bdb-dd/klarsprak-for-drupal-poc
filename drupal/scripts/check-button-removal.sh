#!/bin/bash

# Script to verify Plain Language button has been removed from all text formats

echo "======================================"
echo "Plain Language Button Removal Check"
echo "======================================"
echo ""

SSH_USER="u274214963"
SSH_HOST="drupal-test.digdir.cloud"
SSH_PORT="65002"
SSH_CMD="ssh -p $SSH_PORT"

echo "Checking text format configurations on remote server..."
echo ""

$SSH_CMD $SSH_USER@$SSH_HOST << 'ENDSSH'
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html

echo "Scanning all text format editors..."
echo "------------------------------------"

# Use PHP to check all editor configurations
./vendor/bin/drush ev '
    $entityTypeManager = \Drupal::entityTypeManager();
    $found_button = false;
    
    // Get all text format editors
    $editors = $entityTypeManager->getStorage("editor")->loadMultiple();
    
    foreach ($editors as $editor) {
        $format_id = $editor->id();
        $settings = $editor->getSettings();
        
        // Check if toolbar has plainLanguage button
        if (isset($settings["toolbar"]["items"]) && in_array("plainLanguage", $settings["toolbar"]["items"])) {
            print "❌ Found Plain Language button in: " . $format_id . PHP_EOL;
            $found_button = true;
        } else {
            print "✓ No Plain Language button in: " . $format_id . PHP_EOL;
        }
    }
    
    print PHP_EOL . "------------------------------------" . PHP_EOL;
    
    if ($found_button) {
        print "⚠️  WARNING: Plain Language button still exists in some text formats!" . PHP_EOL;
        print "Run clean-remove-module.sh to completely remove it." . PHP_EOL;
    } else {
        print "✅ SUCCESS: Plain Language button has been removed from all text formats!" . PHP_EOL;
    }
'

echo ""
echo "Checking for any remaining Plain Language configurations..."

# Use PHP to check for plain_language configurations
./vendor/bin/drush ev '
    $configFactory = \Drupal::configFactory();
    $config_names = $configFactory->listAll("plain_language");
    
    if (count($config_names) > 0) {
        print "⚠️  Found " . count($config_names) . " Plain Language configuration(s):" . PHP_EOL;
        foreach ($config_names as $config_name) {
            print "  - " . $config_name . PHP_EOL;
        }
    } else {
        print "✅ No Plain Language configurations found" . PHP_EOL;
    }
'

echo ""
echo "Checking CKEditor plugin registry..."
if ./vendor/bin/drush ev "print json_encode(\Drupal::service('plugin.manager.ckeditor5.plugin')->getDefinitions());" 2>/dev/null | grep -q "plain_language"; then
    echo "⚠️  Plain Language plugin still registered in CKEditor"
else
    echo "✅ Plain Language plugin not registered in CKEditor"
fi

ENDSSH

echo ""
echo "======================================"
echo "Check complete!"
echo "======================================"