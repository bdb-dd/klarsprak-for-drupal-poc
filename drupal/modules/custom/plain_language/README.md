# Plain Language Analysis Module for Drupal

## Overview
A comprehensive Drupal module that integrates advanced klarspråk (plain language) analysis based on ISO 24495-1 standards. Features AI-powered text improvements using GPT-5 and Claude Sonnet 4.1, with full CKEditor 5 integration.

## Features

### Core Analysis
- **ISO 24495-1 Compliance** - Full implementation of Find, Understand, Use, and Target-adapted principles
- **Norwegian Language Analysis** - Specialized analyzers for Norwegian text
- **Real-time Analysis** - Live feedback as users type in CKEditor
- **Comprehensive Scoring** - LIX readability, ISO compliance, and custom metrics

### AI-Powered Improvements
- **24 Specialized Modules** - Targeted improvements for specific text issues
- **Multiple Strategies** - Quick, comprehensive, targeted, and progressive improvement
- **Audience Adaptation** - Automatic adaptation for youth, seniors, professionals, etc.
- **Batch Processing** - Analyze and improve multiple documents at once

### User Interface
- **CKEditor 5 Integration** - Toolbar buttons and sidebar panel
- **Customizable Modules** - Enable/disable specific improvement modules
- **Visual Feedback** - Color-coded highlighting and score gauges
- **Export Reports** - Generate PDF and CSV analysis reports

## Installation

### Requirements
- Drupal 10.x
- PHP 8.1 or higher
- CKEditor 5
- Backend analysis service running (see Backend Setup)

### Module Installation

1. **Download the module**
   ```bash
   cd modules/custom
   git clone [repository-url] plain_language
   ```

2. **Install dependencies**
   ```bash
   composer require drupal/ckeditor5
   ```

3. **Enable the module**
   ```bash
   drush en plain_language -y
   ```

4. **Clear caches**
   ```bash
   drush cr
   ```

### Backend Setup

The module requires the Clojure backend service for full functionality:

1. **Start the backend service**
   ```bash
   cd backend
   OPENAI_API_KEY=your-key ANTHROPIC_API_KEY=your-key clojure -M:run
   ```

2. **Verify connection**
   - Navigate to `/admin/config/content/plain-language/enhanced`
   - Click "Test Connection"
   - Should show "✅ Connection successful!"

## Configuration

### Basic Settings

1. Navigate to **Configuration > Content > Plain Language > Enhanced Settings**

2. **API Configuration**
   - API Endpoint: `http://localhost:8080/api/v2` (or your backend URL)
   - API Timeout: 30 seconds (adjust as needed)
   - API Key: Optional authentication key

3. **Analysis Settings**
   - Enable/disable real-time analysis
   - Set default target audience
   - Configure quality thresholds

### LLM Module Selection

Enable specific AI improvement modules based on your needs:

#### Understanding Modules (Forstå)
- **Sentence Simplification** - Break down complex sentences
- **Technical Term Explanation** - Clarify jargon
- **Concept Clarification** - Make abstract concepts concrete
- **Context Addition** - Add missing background information
- **Readability Optimization** - Optimize for target LIX score

#### Actionability Modules (Bruke)
- **Instruction Clarification** - Make instructions clear
- **Process Visualization** - Structure processes clearly
- **Call-to-Action Enhancement** - Improve action prompts
- **Form Assistance** - Create helpful form field descriptions
- **Contact Optimizer** - Structure contact information
- **Action Planning** - Generate action plans

#### Audience Adaptation (Målgruppetilpasset)
- **Youth Adaptation** - Adapt for teenagers (13-18)
- **Senior Adaptation** - Adapt for seniors (65+)
- **New Speakers** - Adapt for non-native speakers
- **Professional** - Optimize for professional audience
- **Parent/Guardian** - Adapt for parents

#### Cross-cutting Modules
- **Bureaucratic Converter** - Convert to plain language
- **Passive to Active** - Convert voice
- **Gender Neutral** - Ensure inclusive language
- **Cultural Sensitivity** - Ensure cultural appropriateness
- **Legal Compliance** - Simplify legal text accurately
- **Summarization** - Create clear summaries

### UI Customization

Configure how the analysis appears in the editor:
- Show/hide sidebar panel
- Enable inline suggestions
- Display readability gauge
- Show ISO compliance score
- Highlight issues in text

## Usage

### In CKEditor

1. **Analyze Text**
   - Click the "Analyze Text" button in the toolbar
   - View results in the sidebar panel

2. **Quick Improve**
   - Click "Quick Improve" for fast AI improvements
   - Review and accept/reject changes

3. **Apply Specific Module**
   - Select text (or use entire document)
   - Choose module from dropdown
   - Apply and review results

4. **Progressive Improvement**
   - Set target score
   - Click "Progressive Improve"
   - System iterates until target reached

### Keyboard Shortcuts
- `Ctrl+Alt+A` - Analyze text
- `Ctrl+Alt+Q` - Quick improve
- `Ctrl+Alt+M` - Open module menu

## Permissions

Configure user permissions at **People > Permissions**:

- `use plain language analysis` - Basic analysis features
- `use plain language improvements` - AI-powered improvements
- `use adaptation modules` - Audience-specific adaptations
- `use batch processing` - Process multiple documents
- `export plain language reports` - Export PDF/CSV reports

## API Endpoints

The module provides several AJAX endpoints for integration:

- `POST /ajax/plain-language/analyze` - Analyze text
- `POST /ajax/plain-language/improve/quick` - Quick improvement
- `POST /ajax/plain-language/improve/comprehensive` - Full improvement
- `POST /ajax/plain-language/module/apply` - Apply specific module
- `GET /ajax/plain-language/modules/enabled` - List enabled modules

## Troubleshooting

### Backend Connection Issues
- Verify backend service is running
- Check firewall/network settings
- Confirm API endpoint URL is correct
- Test with curl: `curl http://localhost:8080/api/v2/health`

### Module Not Appearing in CKEditor
- Clear Drupal caches: `drush cr`
- Clear browser cache
- Rebuild CKEditor configuration
- Check text format permissions

### Slow Performance
- Enable caching in module settings
- Reduce number of enabled modules
- Use "Quick" strategy for faster results
- Consider increasing API timeout

### No Improvements Generated
- Verify LLM API keys are configured
- Check module selection in settings
- Ensure user has proper permissions
- Review backend logs for errors

## Development

### Module Structure
```
plain_language/
├── config/
│   ├── install/          # Default configuration
│   └── schema/           # Configuration schema
├── css/                  # Stylesheets
├── js/                   # JavaScript files
│   └── ckeditor5_plugins/ # CKEditor plugins
├── src/
│   ├── Controller/       # Controllers
│   ├── Form/            # Configuration forms
│   ├── Plugin/          # Drupal plugins
│   └── Service/         # Services
├── plain_language.info.yml
├── plain_language.libraries.yml
├── plain_language.module
├── plain_language.permissions.yml
├── plain_language.routing.yml
└── plain_language.services.yml
```

### Extending the Module

#### Adding New LLM Modules
1. Add module to backend (Clojure)
2. Update configuration schema
3. Add to settings form
4. Update CKEditor plugin

#### Custom Analysis Rules
1. Extend `PlainLanguageAnalyzer` service
2. Add custom metrics
3. Update scoring algorithms

## Support

For issues and feature requests, please use the issue tracker.

## License

GPL-2.0-or-later

## Credits

Developed for improving Norwegian government communications based on klarspråk principles and ISO 24495-1 standards.