<?php

namespace Drupal\plain_language\Controller;

use Drupal\Core\Controller\ControllerBase;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\DependencyInjection\ContainerInterface;
use GuzzleHttp\ClientInterface;
use Drupal\Core\Config\ConfigFactoryInterface;
use Drupal\Core\Cache\CacheBackendInterface;
use Drupal\Core\Logger\LoggerChannelFactoryInterface;

/**
 * AJAX controller for Plain Language module.
 */
class PlainLanguageAjaxController extends ControllerBase {

  /**
   * The HTTP client.
   *
   * @var \GuzzleHttp\ClientInterface
   */
  protected $httpClient;

  /**
   * The config factory.
   *
   * @var \Drupal\Core\Config\ConfigFactoryInterface
   */
  protected $configFactory;

  /**
   * The cache backend.
   *
   * @var \Drupal\Core\Cache\CacheBackendInterface
   */
  protected $cache;

  /**
   * The logger.
   *
   * @var \Drupal\Core\Logger\LoggerChannelInterface
   */
  protected $logger;

  /**
   * Constructs a PlainLanguageAjaxController object.
   */
  public function __construct(
    ClientInterface $http_client,
    ConfigFactoryInterface $config_factory,
    CacheBackendInterface $cache,
    LoggerChannelFactoryInterface $logger_factory
  ) {
    $this->httpClient = $http_client;
    $this->configFactory = $config_factory;
    $this->cache = $cache;
    $this->logger = $logger_factory->get('plain_language');
  }

  /**
   * {@inheritdoc}
   */
  public static function create(ContainerInterface $container) {
    return new static(
      $container->get('http_client'),
      $container->get('config.factory'),
      $container->get('cache.default'),
      $container->get('logger.factory')
    );
  }

  /**
   * Analyze text for plain language compliance.
   */
  public function analyze(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    
    if (empty($text)) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }
    
    // Check cache first
    $cache_key = 'plain_language:analysis:' . md5($text);
    if ($cached = $this->cache->get($cache_key)) {
      return new JsonResponse($cached->data);
    }
    
    $config = $this->configFactory->get('plain_language.settings');
    $api_endpoint = $config->get('api_endpoint');
    $api_key = $config->get('api_key');
    $timeout = $config->get('api_timeout') ?? 30;
    
    try {
      // Call backend API
      $response = $this->httpClient->request('POST', $api_endpoint . '/iso-compliance/check', [
        'json' => [
          'text' => $text,
          'include_suggestions' => TRUE,
        ],
        'headers' => [
          'X-API-Key' => $api_key,
        ],
        'timeout' => $timeout,
      ]);
      
      $result = json_decode($response->getBody(), TRUE);
      
      // Cache the result
      $this->cache->set($cache_key, $result, time() + 3600);
      
      return new JsonResponse($result);
      
    } catch (\Exception $e) {
      $this->logger->error('Analysis failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Analysis failed'], 500);
    }
  }

  /**
   * Quick improve text using AI.
   */
  public function quickImprove(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    
    if (empty($text)) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }
    
    $config = $this->configFactory->get('plain_language.settings');
    $api_endpoint = $config->get('api_endpoint');
    $api_key = $config->get('api_key');
    
    try {
      $response = $this->httpClient->request('POST', $api_endpoint . '/improve/quick', [
        'json' => ['text' => $text],
        'headers' => ['X-API-Key' => $api_key],
        'timeout' => 60,
      ]);
      
      $result = json_decode($response->getBody(), TRUE);
      return new JsonResponse($result);
      
    } catch (\Exception $e) {
      $this->logger->error('Quick improve failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Improvement failed'], 500);
    }
  }

  /**
   * Apply specific LLM module.
   */
  public function applyModule(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    $module_id = $content['module_id'] ?? '';
    $options = $content['options'] ?? [];
    
    if (empty($text) || empty($module_id)) {
      return new JsonResponse(['error' => 'Text and module_id required'], 400);
    }
    
    // Check if module is enabled
    $config = $this->configFactory->get('plain_language.settings');
    $module_enabled = $this->isModuleEnabled($config, $module_id);
    
    if (!$module_enabled) {
      return new JsonResponse(['error' => 'Module not enabled'], 403);
    }
    
    $api_endpoint = $config->get('api_endpoint');
    $api_key = $config->get('api_key');
    
    try {
      $response = $this->httpClient->request('POST', $api_endpoint . '/module/apply', [
        'json' => [
          'text' => $text,
          'module_id' => $module_id,
          'options' => $options,
        ],
        'headers' => ['X-API-Key' => $api_key],
        'timeout' => 60,
      ]);
      
      $result = json_decode($response->getBody(), TRUE);
      return new JsonResponse($result);
      
    } catch (\Exception $e) {
      $this->logger->error('Module apply failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Module application failed'], 500);
    }
  }

  /**
   * Get recommendations for text improvement.
   */
  public function getRecommendations(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    
    if (empty($text)) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }
    
    $config = $this->configFactory->get('plain_language.settings');
    $api_endpoint = $config->get('api_endpoint');
    $api_key = $config->get('api_key');
    
    try {
      $response = $this->httpClient->request('POST', $api_endpoint . '/recommendations', [
        'json' => ['text' => $text],
        'headers' => ['X-API-Key' => $api_key],
        'timeout' => 30,
      ]);
      
      $result = json_decode($response->getBody(), TRUE);
      return new JsonResponse($result);
      
    } catch (\Exception $e) {
      $this->logger->error('Get recommendations failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Failed to get recommendations'], 500);
    }
  }

  /**
   * Comprehensive improve with all modules.
   */
  public function comprehensiveImprove(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    $audience = $content['audience'] ?? 'general';
    $preserve_formality = $content['preserve_formality'] ?? FALSE;
    
    if (empty($text)) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }
    
    $config = $this->configFactory->get('plain_language.settings');
    $api_endpoint = $config->get('api_endpoint');
    $api_key = $config->get('api_key');
    
    try {
      $response = $this->httpClient->request('POST', $api_endpoint . '/improve/comprehensive', [
        'json' => [
          'text' => $text,
          'audience' => $audience,
          'preserve_formality' => $preserve_formality,
        ],
        'headers' => ['X-API-Key' => $api_key],
        'timeout' => 120,
      ]);
      
      $result = json_decode($response->getBody(), TRUE);
      return new JsonResponse($result);
      
    } catch (\Exception $e) {
      $this->logger->error('Comprehensive improve failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Comprehensive improvement failed'], 500);
    }
  }

  /**
   * Progressive improvement to target score.
   */
  public function progressiveImprove(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    $target_score = $content['target_score'] ?? 80;
    $min_improvement = $content['min_improvement'] ?? 5;
    
    if (empty($text)) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }
    
    $config = $this->configFactory->get('plain_language.settings');
    $api_endpoint = $config->get('api_endpoint');
    $api_key = $config->get('api_key');
    
    try {
      $response = $this->httpClient->request('POST', $api_endpoint . '/improve/progressive', [
        'json' => [
          'text' => $text,
          'target_score' => $target_score,
          'min_improvement' => $min_improvement,
        ],
        'headers' => ['X-API-Key' => $api_key],
        'timeout' => 180,
      ]);
      
      $result = json_decode($response->getBody(), TRUE);
      return new JsonResponse($result);
      
    } catch (\Exception $e) {
      $this->logger->error('Progressive improve failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Progressive improvement failed'], 500);
    }
  }

  /**
   * Get list of enabled modules.
   */
  public function getEnabledModules() {
    $config = $this->configFactory->get('plain_language.settings');
    $llm_config = $config->get('llm_modules');
    
    $enabled_modules = [];
    
    // Collect enabled modules from all categories
    foreach (['understand', 'use', 'target', 'cross_cutting'] as $category) {
      if (isset($llm_config[$category])) {
        foreach ($llm_config[$category] as $module_id => $enabled) {
          if ($enabled) {
            $enabled_modules[] = [
              'id' => $module_id,
              'category' => $category,
              'label' => $this->getModuleLabel($module_id),
            ];
          }
        }
      }
    }
    
    return new JsonResponse(['modules' => $enabled_modules]);
  }

  /**
   * Export analysis report.
   */
  public function exportReport(Request $request) {
    $content = json_decode($request->getContent(), TRUE);
    $text = $content['text'] ?? '';
    $format = $content['format'] ?? 'pdf';
    $analysis = $content['analysis'] ?? [];
    
    if (empty($text)) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }
    
    // Generate report based on format
    try {
      if ($format === 'pdf') {
        $report = $this->generatePdfReport($text, $analysis);
        return new JsonResponse([
          'report' => base64_encode($report),
          'filename' => 'plain-language-report.pdf',
          'mime' => 'application/pdf',
        ]);
      }
      elseif ($format === 'csv') {
        $report = $this->generateCsvReport($text, $analysis);
        return new JsonResponse([
          'report' => $report,
          'filename' => 'plain-language-report.csv',
          'mime' => 'text/csv',
        ]);
      }
      else {
        return new JsonResponse(['error' => 'Invalid format'], 400);
      }
    } catch (\Exception $e) {
      $this->logger->error('Export report failed: @error', ['@error' => $e->getMessage()]);
      return new JsonResponse(['error' => 'Export failed'], 500);
    }
  }

  /**
   * Check if a module is enabled.
   */
  private function isModuleEnabled($config, $module_id) {
    $llm_config = $config->get('llm_modules');
    
    foreach (['understand', 'use', 'target', 'cross_cutting'] as $category) {
      if (isset($llm_config[$category][$module_id])) {
        return $llm_config[$category][$module_id];
      }
    }
    
    return FALSE;
  }

  /**
   * Get human-readable label for module.
   */
  private function getModuleLabel($module_id) {
    $labels = [
      'sentence_simplification' => $this->t('Simplify Sentences'),
      'technical_term_explanation' => $this->t('Explain Technical Terms'),
      'concept_clarification' => $this->t('Clarify Concepts'),
      'context_addition' => $this->t('Add Context'),
      'readability_optimization' => $this->t('Optimize Readability'),
      'instruction_clarification' => $this->t('Clarify Instructions'),
      'process_visualization' => $this->t('Visualize Process'),
      'cta_enhancement' => $this->t('Enhance Call-to-Action'),
      'form_assistance' => $this->t('Form Field Help'),
      'contact_optimizer' => $this->t('Optimize Contact Info'),
      'action_planning' => $this->t('Create Action Plan'),
      'youth_adaptation' => $this->t('Adapt for Youth'),
      'senior_adaptation' => $this->t('Adapt for Seniors'),
      'new_speakers_adaptation' => $this->t('Adapt for New Speakers'),
      'professional_adaptation' => $this->t('Adapt for Professionals'),
      'parent_adaptation' => $this->t('Adapt for Parents'),
      'bureaucratic_converter' => $this->t('Remove Bureaucracy'),
      'passive_to_active' => $this->t('Active Voice'),
      'gender_neutral' => $this->t('Gender Neutral'),
      'cultural_sensitivity' => $this->t('Cultural Sensitivity'),
      'legal_compliance' => $this->t('Legal Simplification'),
      'summarization' => $this->t('Summarize'),
    ];
    
    return $labels[$module_id] ?? $module_id;
  }

  /**
   * Generate PDF report.
   */
  private function generatePdfReport($text, $analysis) {
    // This would use a PDF library like TCPDF or DomPDF
    // For now, return a placeholder
    return "PDF Report for: " . substr($text, 0, 100);
  }

  /**
   * Generate CSV report.
   */
  private function generateCsvReport($text, $analysis) {
    $csv = "Metric,Value\n";
    $csv .= "ISO Score," . ($analysis['iso_score'] ?? 'N/A') . "\n";
    $csv .= "LIX Score," . ($analysis['lix_score'] ?? 'N/A') . "\n";
    $csv .= "Word Count," . str_word_count($text) . "\n";
    $csv .= "Sentence Count," . substr_count($text, '.') . "\n";
    
    return $csv;
  }

}