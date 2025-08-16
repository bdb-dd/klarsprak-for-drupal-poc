# Plain Language Module Deployment Instructions

## Prerequisites
- SSH access to the Drupal server
- Drush installed on the server
- Admin access to the Drupal site

## Deployment Steps

1. **Upload the module archive**
   ```bash
   scp drupal/modules/custom/plain_language.tar.gz user@drupal-test.digdir.cloud:/tmp/
   ```

2. **SSH into the server**
   ```bash
   ssh user@drupal-test.digdir.cloud
   ```

3. **Extract the module to the custom modules directory**
   ```bash
   cd /path/to/drupal/web/modules/custom
   tar -xzf /tmp/plain_language.tar.gz
   rm /tmp/plain_language.tar.gz
   ```

4. **Set proper permissions**
   ```bash
   chown -R www-data:www-data plain_language/
   chmod -R 755 plain_language/
   ```

5. **Enable the module using Drush**
   ```bash
   drush en plain_language -y
   ```

6. **Clear caches**
   ```bash
   drush cr
   ```

7. **Configure permissions**
   - Go to https://drupal-test.digdir.cloud/admin/people/permissions
   - Find "Plain Language" section
   - Assign permissions:
     - "Use plain language analysis" to content editors
     - "Administer plain language settings" to administrators

8. **Configure the module**
   - Visit https://drupal-test.digdir.cloud/admin/config/content/plain-language
   - Configure the desired settings

## Alternative: Using Composer (if available)

If your Drupal installation uses Composer:

1. **Copy module to custom directory on server**
2. **Update composer.json** to include the custom module path
3. **Run composer install**
4. **Enable with Drush**

## Verification

1. Create or edit content with CKEditor 5
2. Look for the "Analyze" button in the editor toolbar
3. Test the plain language analysis functionality

## Troubleshooting

How to solve common composer issues:

https://support.hostinger.com/en/articles/5792082-how-to-solve-common-composer-issues



- If module doesn't appear: `drush cr` and check file permissions
- If CKEditor button missing: Check CKEditor 5 configuration
- If analysis fails: Check error logs at /admin/reports/dblog