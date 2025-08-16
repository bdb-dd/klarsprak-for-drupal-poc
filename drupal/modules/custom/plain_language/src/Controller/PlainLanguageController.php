<?php

namespace Drupal\plain_language\Controller;

use Drupal\Core\Controller\ControllerBase;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\DependencyInjection\ContainerInterface;
use Drupal\plain_language\Service\PlainLanguageAnalyzer;

class PlainLanguageController extends ControllerBase {

  protected $analyzer;

  public function __construct(PlainLanguageAnalyzer $analyzer) {
    $this->analyzer = $analyzer;
  }

  public static function create(ContainerInterface $container) {
    return new static(
      $container->get('plain_language.analyzer')
    );
  }

  public function analyze(Request $request) {
    $content = $request->getContent();
    $data = json_decode($content, TRUE);
    
    if (!isset($data['text'])) {
      return new JsonResponse(['error' => 'No text provided'], 400);
    }

    $results = $this->analyzer->analyze($data['text']);
    
    return new JsonResponse($results);
  }

}