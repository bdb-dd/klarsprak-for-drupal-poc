<?php

namespace Drupal\plain_language\Service;

use Drupal\Core\Config\ConfigFactoryInterface;
use Drupal\Core\StringTranslation\StringTranslationTrait;

class PlainLanguageAnalyzer {

  use StringTranslationTrait;

  protected $configFactory;

  public function __construct(ConfigFactoryInterface $config_factory) {
    $this->configFactory = $config_factory;
  }

  public function analyze($text) {
    $config = $this->configFactory->get('plain_language.settings');
    
    $results = [
      'readability_score' => $this->calculateReadabilityScore($text),
      'sentence_analysis' => $this->analyzeSentences($text),
      'word_analysis' => $this->analyzeWords($text),
      'suggestions' => [],
    ];

    if ($config->get('check_passive_voice')) {
      $results['passive_voice'] = $this->detectPassiveVoice($text);
    }

    $results['suggestions'] = $this->generateSuggestions($results, $config);

    return $results;
  }

  protected function calculateReadabilityScore($text) {
    $sentences = preg_split('/[.!?]+/', $text, -1, PREG_SPLIT_NO_EMPTY);
    $words = str_word_count($text, 0);
    $syllables = $this->countSyllables($text);
    
    if (count($sentences) == 0 || $words == 0) {
      return 0;
    }

    $avgWordsPerSentence = $words / count($sentences);
    $avgSyllablesPerWord = $syllables / $words;
    
    $score = 206.835 - 1.015 * $avgWordsPerSentence - 84.6 * $avgSyllablesPerWord;
    
    return max(0, min(100, round($score)));
  }

  protected function analyzeSentences($text) {
    $sentences = preg_split('/[.!?]+/', $text, -1, PREG_SPLIT_NO_EMPTY);
    $analysis = [
      'count' => count($sentences),
      'avg_length' => 0,
      'long_sentences' => [],
    ];

    if (count($sentences) > 0) {
      $totalWords = 0;
      foreach ($sentences as $index => $sentence) {
        $wordCount = str_word_count($sentence);
        $totalWords += $wordCount;
        
        if ($wordCount > 25) {
          $analysis['long_sentences'][] = [
            'index' => $index,
            'text' => trim($sentence),
            'word_count' => $wordCount,
          ];
        }
      }
      $analysis['avg_length'] = round($totalWords / count($sentences), 1);
    }

    return $analysis;
  }

  protected function analyzeWords($text) {
    $words = str_word_count($text, 1);
    $complexWords = [];
    
    foreach ($words as $word) {
      if ($this->countSyllables($word) > 3) {
        $complexWords[] = strtolower($word);
      }
    }

    return [
      'total' => count($words),
      'complex_count' => count(array_unique($complexWords)),
      'complex_words' => array_unique($complexWords),
    ];
  }

  protected function detectPassiveVoice($text) {
    $passivePatterns = [
      '/\b(is|are|was|were|been|being)\s+\w+ed\b/i',
      '/\b(is|are|was|were|been|being)\s+\w+en\b/i',
    ];

    $matches = [];
    foreach ($passivePatterns as $pattern) {
      preg_match_all($pattern, $text, $found);
      $matches = array_merge($matches, $found[0]);
    }

    return [
      'found' => count($matches) > 0,
      'count' => count($matches),
      'instances' => array_unique($matches),
    ];
  }

  protected function countSyllables($text) {
    $text = strtolower($text);
    $syllableCount = 0;
    $words = str_word_count($text, 1);
    
    foreach ($words as $word) {
      $word = preg_replace('/[^a-z]/', '', $word);
      
      $vowelCount = preg_match_all('/[aeiou]/', $word);
      
      $diphthongs = preg_match_all('/[aeiou]{2}/', $word);
      $vowelCount -= $diphthongs;
      
      if (substr($word, -1) == 'e') {
        $vowelCount--;
      }
      
      $syllableCount += max(1, $vowelCount);
    }
    
    return $syllableCount;
  }

  protected function generateSuggestions($results, $config) {
    $suggestions = [];
    
    if ($results['readability_score'] < $config->get('readability_threshold')) {
      $suggestions[] = [
        'type' => 'readability',
        'message' => $this->t('The readability score is below the recommended threshold. Consider simplifying your text.'),
        'severity' => 'warning',
      ];
    }

    if ($results['sentence_analysis']['avg_length'] > $config->get('max_sentence_length')) {
      $suggestions[] = [
        'type' => 'sentence_length',
        'message' => $this->t('Average sentence length is too high. Break up long sentences.'),
        'severity' => 'warning',
      ];
    }

    if (!empty($results['passive_voice']) && $results['passive_voice']['count'] > 2) {
      $suggestions[] = [
        'type' => 'passive_voice',
        'message' => $this->t('Multiple instances of passive voice detected. Consider using active voice.'),
        'severity' => 'info',
      ];
    }

    if ($results['word_analysis']['complex_count'] > 10) {
      $suggestions[] = [
        'type' => 'complex_words',
        'message' => $this->t('Many complex words detected. Consider using simpler alternatives.'),
        'severity' => 'info',
      ];
    }

    return $suggestions;
  }

}