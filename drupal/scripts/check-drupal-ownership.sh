#!/bin/bash

# Script to check Drupal file ownership on Hostinger
# Usage: ./check-drupal-ownership.sh <drupal-root-path>

set -e

if [ $# -ne 1 ]; then
    echo "Usage: $0 <drupal-root-path>"
    echo "Example: $0 /home/u274214963/domains/drupal-test.digdir.cloud/public_html"
    exit 1
fi

SSH_USER="u274214963"
SSH_PORT="65002"
SSH_HOST="82.198.227.3"
DRUPAL_ROOT=$1

echo "Checking file ownership on Hostinger server..."

ssh -p $SSH_PORT "$SSH_USER@$SSH_HOST" << EOF
    echo "=== Checking Drupal directory ownership ==="
    echo ""
    
    # Check if directory exists
    if [ ! -d "$DRUPAL_ROOT" ]; then
        echo "ERROR: Directory $DRUPAL_ROOT not found!"
        exit 1
    fi
    
    # Show ownership of Drupal root
    echo "1. Drupal root directory ownership:"
    ls -ld "$DRUPAL_ROOT" | awk '{print "   Owner: " \$3 "   Group: " \$4}'
    echo ""
    
    # Show ownership of web directory (if exists)
    if [ -d "$DRUPAL_ROOT/web" ]; then
        echo "2. Web directory ownership:"
        ls -ld "$DRUPAL_ROOT/web" | awk '{print "   Owner: " \$3 "   Group: " \$4}'
        echo ""
    fi
    
    # Show ownership of existing modules
    if [ -d "$DRUPAL_ROOT/web/modules" ]; then
        echo "3. Modules directory ownership:"
        ls -ld "$DRUPAL_ROOT/web/modules" | awk '{print "   Owner: " \$3 "   Group: " \$4}'
        echo ""
    elif [ -d "$DRUPAL_ROOT/modules" ]; then
        echo "3. Modules directory ownership:"
        ls -ld "$DRUPAL_ROOT/modules" | awk '{print "   Owner: " \$3 "   Group: " \$4}'
        echo ""
    fi
    
    # Show current user info
    echo "4. Current SSH user info:"
    echo "   Username: \$(whoami)"
    echo "   User ID: \$(id -u)"
    echo "   Group: \$(id -gn)"
    echo "   Group ID: \$(id -g)"
    echo ""
    
    # Check if we can use sudo
    echo "5. Sudo availability:"
    if command -v sudo &> /dev/null; then
        if sudo -n true 2>/dev/null; then
            echo "   sudo is available and can be used without password"
        else
            echo "   sudo requires password or is not permitted"
        fi
    else
        echo "   sudo is not available"
    fi
    echo ""
    
    # Recommendation
    echo "=== RECOMMENDATION ==="
    echo "Based on the above, you should likely use:"
    echo "   chown -R \$(whoami):\$(id -gn) <your-files>"
    echo "   Instead of: chown -R www-data:www-data <your-files>"
EOF