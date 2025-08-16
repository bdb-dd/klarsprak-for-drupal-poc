<?php

// src/Controller/PlainLanguageController.php
namespace Drupal\plain_language\Controller;

use Drupal\Core\Controller\ControllerBase;
use Drupal\plain_language\Service\PlainLanguageAnalyzer;
use Symfony\Component\DependencyInjection\ContainerInterface;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Drupal\Core\Cache\CacheBackendInterface;

/**
 * Controller for Plain Language API endpoints.
 */
class PlainLanguageController extends ControllerBase {

  /**
   * The plain language analyzer service.
   */
  protected PlainLanguageAnalyzer $analyzer;

  /**
   * The cache backend.
   */
  protected CacheBackendInterface $cache;

  /**
   * Constructs a PlainLanguageController object.
   */
  public function __construct(PlainLanguageAnalyzer $analyzer, CacheBackendInterface $cache) {
    $this->analyzer = $analyzer;
    $this->cache = $cache;
  }

  /**
   * {@inheritdoc}
   */
  public static function create(ContainerInterface $container) {
    return new static(
      $container->get('plain_language.analyzer'),
      $container->get('cache.default')
    );
  }

  /**
   * Analyzes content for plain language compliance.
   */
  public function analyze(Request $request): JsonResponse {
    try {
      $data = json_decode($request->getContent(), TRUE);
      
      if (empty($data['content'])) {
        return new JsonResponse(['error' => 'No content provided'], 400);
      }

      $content = $data['content'];
      $options = $data['options'] ?? [];

      // Check cache first
      $cache_key = 'plain_language:' . md5($content . serialize($options));
      $cached = $this->cache->get($cache_key);
      
      if ($cached) {
        return new JsonResponse($cached->data);
      }

      // Analyze content
      $result = $this->analyzer->analyze($content, $options);

      // Cache result for 1 hour
      $this->cache->set($cache_key, $result, time() + 3600);

      return new JsonResponse($result);

    } catch (\Exception $e) {
      \Drupal::logger('plain_language')->error('Analysis failed: @message', [
        '@message' => $e->getMessage(),
      ]);
      
      return new JsonResponse([
        'error' => 'Analysis failed. Please try again.'
      ], 500);
    }
  }
}

// src/Service/PlainLanguageAnalyzer.php
namespace Drupal\plain_language\Service;

use Drupal\Core\Config\ConfigFactoryInterface;
use Drupal\Core\Logger\LoggerChannelFactoryInterface;
use GuzzleHttp\ClientInterface;

/**
 * Service for analyzing content for plain language compliance.
 */
class PlainLanguageAnalyzer {

  /**
   * The config factory.
   */
  protected ConfigFactoryInterface $configFactory;

  /**
   * The HTTP client.
   */
  protected ClientInterface $httpClient;

  /**
   * The logger.
   */
  protected $logger;

  /**
   * Constructs a PlainLanguageAnalyzer object.
   */
  public function __construct(
    ConfigFactoryInterface $config_factory,
    ClientInterface $http_client,
    LoggerChannelFactoryInterface $logger_factory
  ) {
    $this->configFactory = $config_factory;
    $this->httpClient = $http_client;
    $this->logger = $logger_factory->get('plain_language');
  }

  /**
   * Analyzes content and returns suggestions.
   */
  public function analyze(string $content, array $options = []): array {
    $config = $this->configFactory->get('plain_language.settings');
    
    // Remove HTML tags for analysis
    $text = strip_tags($content);
    
    $suggestions = [];
    $metrics = $this->calculateMetrics($text);

    // Check for common plain language issues
    if ($options['checkComplexity'] ?? TRUE) {
      $suggestions = array_merge($suggestions, $this->checkComplexWords($text));
    }

    if ($options['checkPassiveVoice'] ?? TRUE) {
      $suggestions = array_merge($suggestions, $this->checkPassiveVoice($text));
    }

    if ($options['checkReadability'] ?? TRUE) {
      $suggestions = array_merge($suggestions, $this->checkReadability($text, $metrics));
    }

    if ($options['suggestAlternatives'] ?? TRUE) {
      $suggestions = array_merge($suggestions, $this->suggestSimpleAlternatives($text));
    }

    return [
      'suggestions' => $suggestions,
      'metrics' => $metrics,
      'summary' => $this->generateSummary($metrics, count($suggestions))
    ];
  }

  /**
   * Calculates readability metrics.
   */
  protected function calculateMetrics(string $text): array {
    $sentences = $this->countSentences($text);
    $words = $this->countWords($text);
    $syllables = $this->countSyllables($text);

    $avg_sentence_length = $sentences > 0 ? $words / $sentences : 0;
    $avg_syllables_per_word = $words > 0 ? $syllables / $words : 0;

    // Flesch Reading Ease Score
    $flesch_score = 0;
    if ($sentences > 0 && $words > 0) {
      $flesch_score = 206.835 - (1.015 * $avg_sentence_length) - (84.6 * $avg_syllables_per_word);
      $flesch_score = max(0, min(100, $flesch_score));
    }

    // Grade level (simplified)
    $grade_level = (0.39 * $avg_sentence_length) + (11.8 * $avg_syllables_per_word) - 15.59;
    $grade_level = max(1, $grade_level);

    return [
      'readabilityScore' => round($flesch_score, 1),
      'gradeLevel' => round($grade_level, 1),
      'averageSentenceLength' => round($avg_sentence_length, 1),
      'wordCount' => $words,
      'sentenceCount' => $sentences,
      'syllableCount' => $syllables,
    ];
  }

  /**
   * Checks for complex words and suggests alternatives.
   */
  protected function checkComplexWords(string $text): array {
    $complex_words = [
      'utilize' => 'use',
      'facilitate' => 'help',
      'demonstrate' => 'show',
      'approximately' => 'about',
      'numerous' => 'many',
      'assistance' => 'help',
      'implement' => 'start' ,
      'additional' => 'more',
      'modification' => 'change',
      'documentation' => 'papers',
      'methodology' => 'method',
      'subsequently' => 'then',
      'furthermore' => 'also',
      'nevertheless' => 'but',
      'therefore' => 'so'
    ];

    $suggestions = [];
    
    foreach ($complex_words as $complex => $simple) {
      $pattern = '/\b' . preg_quote($complex, '/') . '\b/i';
      if (preg_match_all($pattern, $text, $matches, PREG_OFFSET_CAPTURE)) {
        foreach ($matches[0] as $match) {
          $suggestions[] = [
            'type' => 'replacement',
            'original' => $match[0],
            'replacement' => $simple,
            'startOffset' => $match[1],
            'endOffset' => $match[1] + strlen($match[0]),
            'explanation' => "Consider using '$simple' instead of '$complex' for clearer communication.",
            'category' => 'word-choice',
            'severity' => 'medium'
          ];
        }
      }
    }

    return $suggestions;
  }

  /**
   * Checks for passive voice usage.
   */
  protected function checkPassiveVoice(string $text): array {
    $suggestions = [];
    
    // Simple passive voice detection patterns
    $passive_patterns = [
      '/\b(is|are|was|were|being|been)\s+\w*ed\b/i',
      '/\b(is|are|was|were|being|been)\s+\w*en\b/i'
    ];

    foreach ($passive_patterns as $pattern) {
      if (preg_match_all($pattern, $text, $matches, PREG_OFFSET_CAPTURE)) {
        foreach ($matches[0] as $match) {
          $suggestions[] = [
            'type' => 'highlight',
            'original' => $match[0],
            'startOffset' => $match[1],
            'endOffset' => $match[1] + strlen($match[0]),
            'explanation' => 'Consider using active voice instead of passive voice for clearer writing.',
            'category' => 'voice',
            'severity' => 'low'
          ];
        }
      }
    }

    return $suggestions;
  }

  /**
   * Suggests alternatives for wordy phrases.
   */
  protected function suggestSimpleAlternatives(string $text): array {
    $wordy_phrases = [
      'in order to' => 'to',
      'due to the fact that' => 'because',
      'for the purpose of' => 'to',
      'with regard to' => 'about',
      'in the event that' => 'if',
      'at this point in time' => 'now',
      'in spite of the fact that' => 'although'
    ];

    $suggestions = [];

    foreach ($wordy_phrases as $wordy => $simple) {
      $pattern = '/\b' . preg_quote($wordy, '/') . '\b/i';
      if (preg_match_all($pattern, $text, $matches, PREG_OFFSET_CAPTURE)) {
        foreach ($matches[0] as $match) {
          $suggestions[] = [
            'type' => 'replacement',
            'original' => $match[0],
            'replacement' => $simple,
            'startOffset' => $match[1],
            'endOffset' => $match[1] + strlen($match[0]),
            'explanation' => "Replace '$wordy' with '$simple' to be more concise.",
            'category' => 'conciseness',
            'severity' => 'medium'
          ];
        }
      }
    }

    return $suggestions;
  }

  /**
   * Checks readability and suggests improvements.
   */
  protected function checkReadability(string $text, array $metrics): array {
    $suggestions = [];
    $config = $this->configFactory->get('plain_language.settings');
    $max_sentence_length = $config->get('max_sentence_length') ?? 20;

    // Check for long sentences
    $sentences = preg_split('/[.!?]+/', $text);
    $offset = 0;

    foreach ($sentences as $sentence) {
      $sentence = trim($sentence);
      if (empty($sentence)) {
        $offset += strlen($sentence) + 1;
        continue;
      }

      $word_count = str_word_count($sentence);
      if ($word_count > $max_sentence_length) {
        $suggestions[] = [
          'type' => 'highlight',
          'original' => $sentence,
          'startOffset' => $offset,
          'endOffset' => $offset + strlen($sentence),
          'explanation' => "This sentence has $word_count words. Consider breaking it into shorter sentences (max $max_sentence_length words).",
          'category' => 'sentence-length',
          'severity' => 'high'
        ];
      }

      $offset += strlen($sentence) + 1;
    }

    return $suggestions;
  }

  /**
   * Helper methods for text analysis.
   */
  protected function countSentences(string $text): int {
    return preg_match_all('/[.!?]+/', $text);
  }

  protected function countWords(string $text): int {
    return str_word_count($text);
  }

  protected function countSyllables(string $text): int {
    $words = str_word_count($text, 1);
    $syllables = 0;
    
    foreach ($words as $word) {
      $syllables += $this->countSyllablesInWord(strtolower($word));
    }
    
    return $syllables;
  }

  protected function countSyllablesInWord(string $word): int {
    $word = preg_replace('/[^a-z]/', '', $word);
    $syllables = preg_match_all('/[aeiouy]+/', $word);
    
    // Adjust for silent e
    if (substr($word, -1) === 'e') {
      $syllables--;
    }
    
    return max(1, $syllables);
  }

  /**
   * Generates a summary of the analysis.
   */
  protected function generateSummary(array $metrics, int $suggestion_count): array {
    $readability = $metrics['readabilityScore'];
    
    if ($readability >= 80) {
      $level = 'excellent';
    } elseif ($readability >= 70) {
      $level = 'good';
    } elseif ($readability >= 60) {
      $level = 'fair';
    } else {
      $level = 'difficult';
    }

    return [
      'readabilityLevel' => $level,
      'suggestionCount' => $suggestion_count,
      'recommendedGradeLevel' => 8,
      'currentGradeLevel' => $metrics['gradeLevel']
    ];
  }
}

// src/Plugin/CKEditor5Plugin/PlainLanguage.php
namespace Drupal\plain_language\Plugin\CKEditor5Plugin;

use Drupal\ckeditor5\Plugin\CKEditor5PluginConfigurableInterface;
use Drupal\ckeditor5\Plugin\CKEditor5PluginConfigurableTrait;
use Drupal\ckeditor5\Plugin\CKEditor5PluginDefault;
use Drupal\Core\Form\FormStateInterface;
use Drupal\editor\EditorInterface;

/**
 * CKEditor 5 Plain Language plugin.
 *
 * @CKEditor5Plugin(
 *   id = "plain_language",
 *   label = @Translation("Plain Language"),
 *   elements = FALSE,
 *   library = "plain_language/ckeditor5_plugin"
 * )
 */
class PlainLanguage extends CKEditor5PluginDefault implements CKEditor5PluginConfigurableInterface {

  use CKEditor5PluginConfigurableTrait;

  /**
   * {@inheritdoc}
   */
  public function defaultConfiguration() {
    return [
      'real_time_analysis' => FALSE,
      'auto_check_on_save' => TRUE,
    ];
  }

  /**
   * {@inheritdoc}
   */
  public function buildConfigurationForm(array $form, FormStateInterface $form_state) {
    $form['real_time_analysis'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Real-time analysis'),
      '#description' => $this->t('Analyze content as users type (may impact performance).'),
      '#default_value' => $this->configuration['real_time_analysis'],
    ];

    $form['auto_check_on_save'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Auto-check on save'),
      '#description' => $this->t('Automatically run plain language check when content is saved.'),
      '#default_value' => $this->configuration['auto_check_on_save'],
    ];

    return $form;
  }

  /**
   * {@inheritdoc}
   */
  public function validateConfigurationForm(array &$form, FormStateInterface $form_state) {
    // Add validation if needed.
  }

  /**
   * {@inheritdoc}
   */
  public function submitConfigurationForm(array &$form, FormStateInterface $form_state) {
    $this->configuration['real_time_analysis'] = $form_state->getValue('real_time_analysis');
    $this->configuration['auto_check_on_save'] = $form_state->getValue('auto_check_on_save');
  }

  /**
   * {@inheritdoc}
   */
  public function getDynamicPluginConfig(array $static_plugin_config, EditorInterface $editor): array {
    return [
      'plainLanguage' => [
        'realTimeAnalysis' => $this->configuration['real_time_analysis'],
        'autoCheckOnSave' => $this->configuration['auto_check_on_save'],
        'apiEndpoint' => '/api/plain-language/analyze',
      ],
    ];
  }
}