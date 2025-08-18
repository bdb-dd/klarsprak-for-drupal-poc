<?php

namespace Drupal\plain_language\Form;

use Drupal\Core\Form\ConfigFormBase;
use Drupal\Core\Form\FormStateInterface;
use Drupal\Core\Url;
use Drupal\Core\Link;
use Symfony\Component\DependencyInjection\ContainerInterface;
use GuzzleHttp\ClientInterface;
use Drupal\Core\Config\ConfigFactoryInterface;

/**
 * Enhanced configuration form for Plain Language module.
 */
class PlainLanguageEnhancedSettingsForm extends ConfigFormBase {

  /**
   * The HTTP client.
   *
   * @var \GuzzleHttp\ClientInterface
   */
  protected $httpClient;

  /**
   * Constructs a PlainLanguageEnhancedSettingsForm object.
   */
  public function __construct(ConfigFactoryInterface $config_factory, ClientInterface $http_client) {
    parent::__construct($config_factory);
    $this->httpClient = $http_client;
  }

  /**
   * {@inheritdoc}
   */
  public static function create(ContainerInterface $container) {
    return new static(
      $container->get('config.factory'),
      $container->get('http_client')
    );
  }

  /**
   * {@inheritdoc}
   */
  public function getFormId() {
    return 'plain_language_enhanced_settings';
  }

  /**
   * {@inheritdoc}
   */
  protected function getEditableConfigNames() {
    return ['plain_language.settings'];
  }

  /**
   * {@inheritdoc}
   */
  public function buildForm(array $form, FormStateInterface $form_state) {
    $config = $this->config('plain_language.settings');

    // Add CSS for better form styling
    $form['#attached']['library'][] = 'plain_language/admin';

    // Basic Settings
    $form['basic'] = [
      '#type' => 'details',
      '#title' => $this->t('Basic Settings'),
      '#open' => TRUE,
      '#description' => $this->t('Configure basic plain language analysis settings.'),
    ];

    $form['basic']['enabled'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable plain language analysis'),
      '#default_value' => $config->get('enabled') ?? TRUE,
      '#description' => $this->t('Enable or disable the plain language analysis functionality.'),
    ];

    $form['basic']['real_time_analysis'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable real-time analysis'),
      '#default_value' => $config->get('real_time_analysis') ?? FALSE,
      '#description' => $this->t('Analyze text as users type. May impact performance on large documents.'),
      '#states' => [
        'visible' => [
          ':input[name="enabled"]' => ['checked' => TRUE],
        ],
      ],
    ];

    $form['basic']['default_audience'] = [
      '#type' => 'select',
      '#title' => $this->t('Default target audience'),
      '#options' => [
        'general' => $this->t('General public'),
        'youth' => $this->t('Youth (13-18 years)'),
        'senior' => $this->t('Seniors (65+ years)'),
        'new_speakers' => $this->t('New Norwegian speakers'),
        'professional' => $this->t('Professional audience'),
        'parent' => $this->t('Parents/Guardians'),
      ],
      '#default_value' => $config->get('default_audience') ?? 'general',
      '#description' => $this->t('Select the default target audience for text analysis.'),
    ];

    // Backend API Settings
    $form['api'] = [
      '#type' => 'details',
      '#title' => $this->t('Backend API Configuration'),
      '#open' => TRUE,
      '#description' => $this->t('Configure connection to the klarspråk analysis backend service.'),
    ];

    $form['api']['api_endpoint'] = [
      '#type' => 'textfield',
      '#title' => $this->t('API Endpoint URL'),
      '#default_value' => $config->get('api_endpoint') ?? 'http://localhost:8080/api/v2',
      '#description' => $this->t('The URL of the backend analysis service (e.g., http://localhost:8080/api/v2).'),
      '#required' => TRUE,
    ];

    $form['api']['api_timeout'] = [
      '#type' => 'number',
      '#title' => $this->t('API Timeout'),
      '#default_value' => $config->get('api_timeout') ?? 30,
      '#description' => $this->t('Maximum time in seconds to wait for API responses.'),
      '#min' => 5,
      '#max' => 120,
    ];

    $form['api']['api_key'] = [
      '#type' => 'textfield',
      '#title' => $this->t('API Key'),
      '#default_value' => $config->get('api_key') ?? '',
      '#description' => $this->t('Optional API key for authentication (if required).'),
    ];

    $form['api']['test_connection'] = [
      '#type' => 'button',
      '#value' => $this->t('Test Connection'),
      '#ajax' => [
        'callback' => '::testApiConnection',
        'wrapper' => 'api-test-result',
      ],
    ];

    $form['api']['test_result'] = [
      '#type' => 'markup',
      '#markup' => '<div id="api-test-result"></div>',
    ];

    // Analysis Thresholds
    $form['thresholds'] = [
      '#type' => 'details',
      '#title' => $this->t('Analysis Thresholds'),
      '#open' => FALSE,
      '#description' => $this->t('Configure quality thresholds for text analysis.'),
    ];

    $form['thresholds']['max_sentence_length'] = [
      '#type' => 'number',
      '#title' => $this->t('Maximum sentence length (words)'),
      '#default_value' => $config->get('thresholds.max_sentence_length') ?? 20,
      '#min' => 10,
      '#max' => 50,
      '#description' => $this->t('Sentences longer than this will be flagged.'),
    ];

    $form['thresholds']['max_word_length'] = [
      '#type' => 'number',
      '#title' => $this->t('Maximum word length (characters)'),
      '#default_value' => $config->get('thresholds.max_word_length') ?? 15,
      '#min' => 10,
      '#max' => 25,
      '#description' => $this->t('Words longer than this will be flagged as complex.'),
    ];

    $form['thresholds']['target_lix_score'] = [
      '#type' => 'number',
      '#title' => $this->t('Target LIX readability score'),
      '#default_value' => $config->get('thresholds.target_lix_score') ?? 40,
      '#min' => 20,
      '#max' => 60,
      '#description' => $this->t('Target LIX score (20-30: very easy, 30-40: easy, 40-50: medium, 50-60: difficult).'),
    ];

    $form['thresholds']['min_iso_score'] = [
      '#type' => 'number',
      '#title' => $this->t('Minimum ISO 24495-1 compliance score'),
      '#default_value' => $config->get('thresholds.min_iso_score') ?? 70,
      '#min' => 0,
      '#max' => 100,
      '#description' => $this->t('Minimum acceptable ISO compliance score (0-100).'),
    ];

    // LLM Modules Configuration
    $form['llm_modules'] = [
      '#type' => 'details',
      '#title' => $this->t('LLM Improvement Modules'),
      '#open' => TRUE,
      '#description' => $this->t('Select which AI-powered improvement modules to enable in the editor.'),
    ];

    $form['llm_modules']['enabled'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable LLM improvements'),
      '#default_value' => $config->get('llm_modules.enabled') ?? TRUE,
      '#description' => $this->t('Enable AI-powered text improvements using GPT-5 and Claude.'),
    ];

    $form['llm_modules']['strategy'] = [
      '#type' => 'select',
      '#title' => $this->t('Default improvement strategy'),
      '#options' => [
        'quick' => $this->t('Quick - Fast improvements for critical issues'),
        'comprehensive' => $this->t('Comprehensive - Full analysis and improvement'),
        'targeted' => $this->t('Targeted - Focus on specific aspects'),
        'progressive' => $this->t('Progressive - Iterate until target score reached'),
      ],
      '#default_value' => $config->get('llm_modules.strategy') ?? 'quick',
      '#description' => $this->t('Choose the default AI improvement strategy.'),
      '#states' => [
        'visible' => [
          ':input[name="llm_modules[enabled]"]' => ['checked' => TRUE],
        ],
      ],
    ];

    // Understanding Modules
    $form['llm_modules']['understand'] = [
      '#type' => 'fieldset',
      '#title' => $this->t('Understanding (Forstå) Modules'),
      '#states' => [
        'visible' => [
          ':input[name="llm_modules[enabled]"]' => ['checked' => TRUE],
        ],
      ],
    ];

    $understanding_modules = [
      'sentence_simplification' => $this->t('Sentence Simplification - Break down complex sentences'),
      'technical_term_explanation' => $this->t('Technical Term Explanation - Clarify jargon'),
      'concept_clarification' => $this->t('Concept Clarification - Make abstract concepts concrete'),
      'context_addition' => $this->t('Context Addition - Add missing background information'),
      'readability_optimization' => $this->t('Readability Optimization - Optimize for target LIX score'),
    ];

    foreach ($understanding_modules as $key => $label) {
      $form['llm_modules']['understand'][$key] = [
        '#type' => 'checkbox',
        '#title' => $label,
        '#default_value' => $config->get("llm_modules.understand.$key") ?? TRUE,
      ];
    }

    // Use/Action Modules
    $form['llm_modules']['use'] = [
      '#type' => 'fieldset',
      '#title' => $this->t('Actionability (Bruke) Modules'),
      '#states' => [
        'visible' => [
          ':input[name="llm_modules[enabled]"]' => ['checked' => TRUE],
        ],
      ],
    ];

    $use_modules = [
      'instruction_clarification' => $this->t('Instruction Clarification - Make instructions clear'),
      'process_visualization' => $this->t('Process Visualization - Structure processes clearly'),
      'cta_enhancement' => $this->t('Call-to-Action Enhancement - Improve action prompts'),
      'form_assistance' => $this->t('Form Assistance - Create helpful form field descriptions'),
      'contact_optimizer' => $this->t('Contact Optimizer - Structure contact information'),
      'action_planning' => $this->t('Action Planning - Generate action plans'),
    ];

    foreach ($use_modules as $key => $label) {
      $form['llm_modules']['use'][$key] = [
        '#type' => 'checkbox',
        '#title' => $label,
        '#default_value' => $config->get("llm_modules.use.$key") ?? TRUE,
      ];
    }

    // Target Adaptation Modules
    $form['llm_modules']['target'] = [
      '#type' => 'fieldset',
      '#title' => $this->t('Audience Adaptation (Målgruppetilpasset) Modules'),
      '#states' => [
        'visible' => [
          ':input[name="llm_modules[enabled]"]' => ['checked' => TRUE],
        ],
      ],
    ];

    $target_modules = [
      'youth_adaptation' => $this->t('Youth Adaptation - Adapt for teenagers (13-18)'),
      'senior_adaptation' => $this->t('Senior Adaptation - Adapt for seniors (65+)'),
      'new_speakers_adaptation' => $this->t('New Speakers - Adapt for non-native speakers'),
      'professional_adaptation' => $this->t('Professional - Optimize for professional audience'),
      'parent_adaptation' => $this->t('Parent/Guardian - Adapt for parents'),
    ];

    foreach ($target_modules as $key => $label) {
      $form['llm_modules']['target'][$key] = [
        '#type' => 'checkbox',
        '#title' => $label,
        '#default_value' => $config->get("llm_modules.target.$key") ?? TRUE,
      ];
    }

    // Cross-cutting Modules
    $form['llm_modules']['cross_cutting'] = [
      '#type' => 'fieldset',
      '#title' => $this->t('Cross-cutting Modules'),
      '#states' => [
        'visible' => [
          ':input[name="llm_modules[enabled]"]' => ['checked' => TRUE],
        ],
      ],
    ];

    $cross_cutting_modules = [
      'bureaucratic_converter' => $this->t('Bureaucratic Converter - Convert to plain language'),
      'passive_to_active' => $this->t('Passive to Active - Convert voice'),
      'gender_neutral' => $this->t('Gender Neutral - Ensure inclusive language'),
      'cultural_sensitivity' => $this->t('Cultural Sensitivity - Ensure cultural appropriateness'),
      'legal_compliance' => $this->t('Legal Compliance - Simplify legal text accurately'),
      'summarization' => $this->t('Summarization - Create clear summaries'),
    ];

    foreach ($cross_cutting_modules as $key => $label) {
      $form['llm_modules']['cross_cutting'][$key] = [
        '#type' => 'checkbox',
        '#title' => $label,
        '#default_value' => $config->get("llm_modules.cross_cutting.$key") ?? TRUE,
      ];
    }

    // UI Settings
    $form['ui_settings'] = [
      '#type' => 'details',
      '#title' => $this->t('User Interface Settings'),
      '#open' => FALSE,
      '#description' => $this->t('Configure how the analysis is displayed in the editor.'),
    ];

    $form['ui_settings']['show_sidebar'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Show analysis sidebar'),
      '#default_value' => $config->get('ui_settings.show_sidebar') ?? TRUE,
      '#description' => $this->t('Display real-time analysis in a sidebar panel.'),
    ];

    $form['ui_settings']['show_inline_suggestions'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Show inline suggestions'),
      '#default_value' => $config->get('ui_settings.show_inline_suggestions') ?? TRUE,
      '#description' => $this->t('Display improvement suggestions directly in the text.'),
    ];

    $form['ui_settings']['show_readability_gauge'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Show readability gauge'),
      '#default_value' => $config->get('ui_settings.show_readability_gauge') ?? TRUE,
      '#description' => $this->t('Display a visual gauge showing readability score.'),
    ];

    $form['ui_settings']['show_iso_compliance'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Show ISO compliance score'),
      '#default_value' => $config->get('ui_settings.show_iso_compliance') ?? TRUE,
      '#description' => $this->t('Display ISO 24495-1 compliance score.'),
    ];

    $form['ui_settings']['highlight_issues'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Highlight issues in text'),
      '#default_value' => $config->get('ui_settings.highlight_issues') ?? TRUE,
      '#description' => $this->t('Highlight problematic text with colors.'),
    ];

    // Advanced Features
    $form['features'] = [
      '#type' => 'details',
      '#title' => $this->t('Advanced Features'),
      '#open' => FALSE,
      '#description' => $this->t('Enable advanced functionality.'),
    ];

    $form['features']['batch_processing'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable batch document processing'),
      '#default_value' => $config->get('features.batch_processing') ?? FALSE,
      '#description' => $this->t('Process multiple documents at once.'),
    ];

    $form['features']['progressive_improvement'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable progressive improvement'),
      '#default_value' => $config->get('features.progressive_improvement') ?? TRUE,
      '#description' => $this->t('Iteratively improve text until target score is reached.'),
    ];

    $form['features']['auto_improve'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Auto-improve on save'),
      '#default_value' => $config->get('features.auto_improve') ?? FALSE,
      '#description' => $this->t('Automatically apply improvements when saving content.'),
    ];

    $form['features']['export_reports'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable report export'),
      '#default_value' => $config->get('features.export_reports') ?? TRUE,
      '#description' => $this->t('Allow users to export analysis reports as PDF or CSV.'),
    ];

    $form['features']['compare_versions'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable version comparison'),
      '#default_value' => $config->get('features.compare_versions') ?? TRUE,
      '#description' => $this->t('Compare original and improved text side-by-side.'),
    ];

    return parent::buildForm($form, $form_state);
  }

  /**
   * Test API connection callback.
   */
  public function testApiConnection(array &$form, FormStateInterface $form_state) {
    $endpoint = $form_state->getValue('api_endpoint');
    $timeout = $form_state->getValue('api_timeout') ?? 30;
    
    try {
      $response = $this->httpClient->request('GET', $endpoint . '/health', [
        'timeout' => $timeout,
        'http_errors' => FALSE,
      ]);
      
      $status_code = $response->getStatusCode();
      if ($status_code === 200) {
        $body = json_decode($response->getBody(), TRUE);
        $modules_count = $body['modules_loaded'] ?? 0;
        $llm_enabled = $body['llm_enabled'] ?? FALSE;
        
        $message = $this->t('✅ Connection successful! Backend version: @version, Modules loaded: @modules, LLM: @llm', [
          '@version' => $body['version'] ?? 'Unknown',
          '@modules' => $modules_count,
          '@llm' => $llm_enabled ? 'Enabled' : 'Disabled',
        ]);
        $class = 'messages messages--status';
      }
      else {
        $message = $this->t('⚠️ Connection failed. Status code: @code', ['@code' => $status_code]);
        $class = 'messages messages--warning';
      }
    }
    catch (\Exception $e) {
      $message = $this->t('❌ Connection error: @error', ['@error' => $e->getMessage()]);
      $class = 'messages messages--error';
    }
    
    $element = [
      '#markup' => '<div class="' . $class . '">' . $message . '</div>',
    ];
    
    return $element;
  }

  /**
   * {@inheritdoc}
   */
  public function validateForm(array &$form, FormStateInterface $form_state) {
    // Validate API endpoint URL
    $endpoint = $form_state->getValue('api_endpoint');
    if (!filter_var($endpoint, FILTER_VALIDATE_URL)) {
      $form_state->setErrorByName('api_endpoint', $this->t('Please enter a valid URL.'));
    }
    
    // Validate that at least one module is selected if LLM is enabled
    if ($form_state->getValue(['llm_modules', 'enabled'])) {
      $has_module = FALSE;
      foreach (['understand', 'use', 'target', 'cross_cutting'] as $category) {
        $modules = $form_state->getValue(['llm_modules', $category]);
        if ($modules && array_filter($modules)) {
          $has_module = TRUE;
          break;
        }
      }
      
      if (!$has_module) {
        $form_state->setErrorByName('llm_modules', $this->t('Please select at least one LLM module to enable.'));
      }
    }
  }

  /**
   * {@inheritdoc}
   */
  public function submitForm(array &$form, FormStateInterface $form_state) {
    $config = $this->config('plain_language.settings');
    
    // Save basic settings
    $config->set('enabled', $form_state->getValue('enabled'))
      ->set('real_time_analysis', $form_state->getValue('real_time_analysis'))
      ->set('default_audience', $form_state->getValue('default_audience'));
    
    // Save API settings
    $config->set('api_endpoint', $form_state->getValue('api_endpoint'))
      ->set('api_timeout', $form_state->getValue('api_timeout'))
      ->set('api_key', $form_state->getValue('api_key'));
    
    // Save thresholds
    $config->set('thresholds.max_sentence_length', $form_state->getValue('max_sentence_length'))
      ->set('thresholds.max_word_length', $form_state->getValue('max_word_length'))
      ->set('thresholds.target_lix_score', $form_state->getValue('target_lix_score'))
      ->set('thresholds.min_iso_score', $form_state->getValue('min_iso_score'));
    
    // Save LLM modules configuration
    $llm_config = $form_state->getValue('llm_modules');
    $config->set('llm_modules', $llm_config);
    
    // Save UI settings
    $ui_settings = $form_state->getValue('ui_settings');
    $config->set('ui_settings', $ui_settings);
    
    // Save advanced features
    $features = $form_state->getValue('features');
    $config->set('features', $features);
    
    $config->save();
    
    parent::submitForm($form, $form_state);
    
    // Clear CKEditor cache to apply new settings
    \Drupal::service('plugin.manager.ckeditor5.plugin')->clearCachedDefinitions();
    
    $this->messenger()->addMessage($this->t('Configuration saved successfully. Clear your browser cache to see changes in the editor.'));
  }

}