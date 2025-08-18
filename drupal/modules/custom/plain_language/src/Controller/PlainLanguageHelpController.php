<?php

namespace Drupal\plain_language\Controller;

use Drupal\Core\Controller\ControllerBase;
use Symfony\Component\HttpFoundation\Response;

/**
 * Controller for help and documentation pages.
 */
class PlainLanguageHelpController extends ControllerBase {

  /**
   * Display help page.
   */
  public function help() {
    $build = [
      '#theme' => 'plain_language_help',
      '#content' => [
        'title' => $this->t('Plain Language Analysis Help'),
        'sections' => $this->getHelpSections(),
      ],
      '#attached' => [
        'library' => ['plain_language/help-styles'],
      ],
    ];

    // If theme doesn't exist, use markup
    return [
      '#markup' => $this->renderHelpPage(),
      '#attached' => [
        'library' => ['plain_language/admin-styles'],
      ],
    ];
  }

  /**
   * Display module documentation.
   */
  public function moduleDocumentation() {
    return [
      '#markup' => $this->renderDocumentationPage(),
      '#attached' => [
        'library' => ['plain_language/admin-styles'],
      ],
    ];
  }

  /**
   * Get help sections.
   */
  private function getHelpSections() {
    return [
      'getting_started' => [
        'title' => $this->t('Getting Started'),
        'content' => $this->t('The Plain Language module helps you write clear, accessible content following ISO 24495-1 standards.'),
      ],
      'using_editor' => [
        'title' => $this->t('Using the Editor'),
        'content' => $this->t('Click the "Analyze Text" button in CKEditor to check your content. Use the sidebar to see detailed scores and suggestions.'),
      ],
      'llm_modules' => [
        'title' => $this->t('LLM Improvement Modules'),
        'content' => $this->t('Configure which AI-powered improvement modules to use in the enhanced settings page.'),
      ],
      'api_configuration' => [
        'title' => $this->t('API Configuration'),
        'content' => $this->t('Set up the backend service endpoint and API keys in the module settings.'),
      ],
    ];
  }

  /**
   * Render help page HTML.
   */
  private function renderHelpPage() {
    $output = '<div class="plain-language-help">';
    $output .= '<h1>' . $this->t('Plain Language Analysis Help') . '</h1>';
    
    $output .= '<section class="help-section">';
    $output .= '<h2>' . $this->t('Getting Started') . '</h2>';
    $output .= '<p>' . $this->t('The Plain Language module helps you write clear, accessible content following ISO 24495-1 standards and Norwegian Klarspråk principles.') . '</p>';
    $output .= '<ul>';
    $output .= '<li>' . $this->t('Enable the module in your text formats') . '</li>';
    $output .= '<li>' . $this->t('Configure the backend service endpoint') . '</li>';
    $output .= '<li>' . $this->t('Select which LLM modules to activate') . '</li>';
    $output .= '<li>' . $this->t('Start analyzing and improving your content') . '</li>';
    $output .= '</ul>';
    $output .= '</section>';
    
    $output .= '<section class="help-section">';
    $output .= '<h2>' . $this->t('Using the CKEditor Plugin') . '</h2>';
    $output .= '<p>' . $this->t('The Plain Language button appears in your CKEditor toolbar:') . '</p>';
    $output .= '<ol>';
    $output .= '<li>' . $this->t('Select text or analyze the entire document') . '</li>';
    $output .= '<li>' . $this->t('Click "Analyze Text" to check compliance') . '</li>';
    $output .= '<li>' . $this->t('View scores in the sidebar panel') . '</li>';
    $output .= '<li>' . $this->t('Use "Quick Improve" for instant AI suggestions') . '</li>';
    $output .= '<li>' . $this->t('Select specific modules from the dropdown for targeted improvements') . '</li>';
    $output .= '</ol>';
    $output .= '</section>';
    
    $output .= '<section class="help-section">';
    $output .= '<h2>' . $this->t('Understanding Scores') . '</h2>';
    $output .= '<p>' . $this->t('Content is evaluated on four ISO 24495-1 principles:') . '</p>';
    $output .= '<dl>';
    $output .= '<dt>' . $this->t('Find (0-100)') . '</dt>';
    $output .= '<dd>' . $this->t('How easily readers can locate information') . '</dd>';
    $output .= '<dt>' . $this->t('Understand (0-100)') . '</dt>';
    $output .= '<dd>' . $this->t('How clear and comprehensible the text is') . '</dd>';
    $output .= '<dt>' . $this->t('Use (0-100)') . '</dt>';
    $output .= '<dd>' . $this->t('How actionable and practical the content is') . '</dd>';
    $output .= '<dt>' . $this->t('Target-adapted (0-100)') . '</dt>';
    $output .= '<dd>' . $this->t('How well the text suits your audience') . '</dd>';
    $output .= '</dl>';
    $output .= '</section>';
    
    $output .= '<section class="help-section">';
    $output .= '<h2>' . $this->t('LLM Improvement Modules') . '</h2>';
    $output .= '<p>' . $this->t('24 specialized AI modules help improve different aspects of your text:') . '</p>';
    $output .= '<ul>';
    $output .= '<li><strong>' . $this->t('Understanding modules:') . '</strong> ' . $this->t('Simplify sentences, explain terms, improve structure') . '</li>';
    $output .= '<li><strong>' . $this->t('Action modules:') . '</strong> ' . $this->t('Clarify instructions, enhance CTAs, add examples') . '</li>';
    $output .= '<li><strong>' . $this->t('Audience modules:') . '</strong> ' . $this->t('Adapt for youth, seniors, professionals, etc.') . '</li>';
    $output .= '<li><strong>' . $this->t('Cross-cutting modules:') . '</strong> ' . $this->t('Convert bureaucratic language, fix passive voice, etc.') . '</li>';
    $output .= '</ul>';
    $output .= '</section>';
    
    $output .= '</div>';
    
    return $output;
  }

  /**
   * Render documentation page HTML.
   */
  private function renderDocumentationPage() {
    $output = '<div class="plain-language-documentation">';
    $output .= '<h1>' . $this->t('Plain Language Module Documentation') . '</h1>';
    
    $output .= '<section class="doc-section">';
    $output .= '<h2>' . $this->t('Architecture Overview') . '</h2>';
    $output .= '<p>' . $this->t('The Plain Language module consists of:') . '</p>';
    $output .= '<ul>';
    $output .= '<li>' . $this->t('Drupal module with CKEditor 5 plugin') . '</li>';
    $output .= '<li>' . $this->t('Clojure backend service for text analysis') . '</li>';
    $output .= '<li>' . $this->t('24 LLM-powered improvement modules') . '</li>';
    $output .= '<li>' . $this->t('Intelligent orchestration system') . '</li>';
    $output .= '</ul>';
    $output .= '</section>';
    
    $output .= '<section class="doc-section">';
    $output .= '<h2>' . $this->t('Configuration') . '</h2>';
    $output .= '<h3>' . $this->t('Backend Service') . '</h3>';
    $output .= '<pre><code>';
    $output .= "# Local development\n";
    $output .= "cd backend\n";
    $output .= "PORT=8081 clojure -M:run\n\n";
    $output .= "# Docker\n";
    $output .= "docker-compose up -d\n";
    $output .= '</code></pre>';
    
    $output .= '<h3>' . $this->t('API Endpoints') . '</h3>';
    $output .= '<pre><code>';
    $output .= "POST /api/v2/plain-language/analyze\n";
    $output .= "POST /api/v2/iso-compliance/check\n";
    $output .= "POST /api/v2/llm/improve\n";
    $output .= "POST /api/v2/llm/quick-improve\n";
    $output .= '</code></pre>';
    $output .= '</section>';
    
    $output .= '<section class="doc-section">';
    $output .= '<h2>' . $this->t('Module Settings') . '</h2>';
    $output .= '<p>' . $this->t('Configure at: /admin/config/content/plain-language/enhanced') . '</p>';
    $output .= '<ul>';
    $output .= '<li>' . $this->t('Backend API endpoint URL') . '</li>';
    $output .= '<li>' . $this->t('Request timeout (30-120 seconds)') . '</li>';
    $output .= '<li>' . $this->t('Enable/disable specific LLM modules') . '</li>';
    $output .= '<li>' . $this->t('Default improvement strategy') . '</li>';
    $output .= '</ul>';
    $output .= '</section>';
    
    $output .= '<section class="doc-section">';
    $output .= '<h2>' . $this->t('Permissions') . '</h2>';
    $output .= '<ul>';
    $output .= '<li><code>use plain language analysis</code> - ' . $this->t('Basic text analysis') . '</li>';
    $output .= '<li><code>use plain language improvements</code> - ' . $this->t('AI-powered improvements') . '</li>';
    $output .= '<li><code>administer plain language</code> - ' . $this->t('Module configuration') . '</li>';
    $output .= '</ul>';
    $output .= '</section>';
    
    $output .= '<section class="doc-section">';
    $output .= '<h2>' . $this->t('Troubleshooting') . '</h2>';
    $output .= '<dl>';
    $output .= '<dt>' . $this->t('Backend connection failed') . '</dt>';
    $output .= '<dd>' . $this->t('Check the API endpoint URL and ensure the backend service is running') . '</dd>';
    $output .= '<dt>' . $this->t('LLM features not working') . '</dt>';
    $output .= '<dd>' . $this->t('Verify API keys are configured in the backend .env file') . '</dd>';
    $output .= '<dt>' . $this->t('CKEditor button missing') . '</dt>';
    $output .= '<dd>' . $this->t('Clear caches and check text format configuration') . '</dd>';
    $output .= '</dl>';
    $output .= '</section>';
    
    $output .= '</div>';
    
    return $output;
  }

}