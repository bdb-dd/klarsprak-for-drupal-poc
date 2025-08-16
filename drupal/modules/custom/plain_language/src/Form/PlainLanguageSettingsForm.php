<?php

namespace Drupal\plain_language\Form;

use Drupal\Core\Form\ConfigFormBase;
use Drupal\Core\Form\FormStateInterface;

class PlainLanguageSettingsForm extends ConfigFormBase {

  protected function getEditableConfigNames() {
    return ['plain_language.settings'];
  }

  public function getFormId() {
    return 'plain_language_settings';
  }

  public function buildForm(array $form, FormStateInterface $form_state) {
    $config = $this->config('plain_language.settings');

    $form['api_endpoint'] = [
      '#type' => 'textfield',
      '#title' => $this->t('API Endpoint'),
      '#description' => $this->t('External API endpoint for advanced analysis (optional)'),
      '#default_value' => $config->get('api_endpoint'),
    ];

    $form['readability_threshold'] = [
      '#type' => 'number',
      '#title' => $this->t('Readability Threshold'),
      '#description' => $this->t('Minimum readability score (0-100)'),
      '#default_value' => $config->get('readability_threshold'),
      '#min' => 0,
      '#max' => 100,
    ];

    $form['max_sentence_length'] = [
      '#type' => 'number',
      '#title' => $this->t('Maximum Sentence Length'),
      '#description' => $this->t('Maximum recommended sentence length in words'),
      '#default_value' => $config->get('max_sentence_length'),
      '#min' => 10,
      '#max' => 50,
    ];

    $form['check_passive_voice'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Check Passive Voice'),
      '#description' => $this->t('Enable passive voice detection'),
      '#default_value' => $config->get('check_passive_voice'),
    ];

    $form['enable_real_time'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable Real-time Analysis'),
      '#description' => $this->t('Show analysis while typing (may impact performance)'),
      '#default_value' => $config->get('enable_real_time'),
    ];

    $form['external_service'] = [
      '#type' => 'select',
      '#title' => $this->t('External Service'),
      '#options' => [
        'none' => $this->t('None'),
        'grammarly' => $this->t('Grammarly API'),
        'custom' => $this->t('Custom Service'),
      ],
      '#default_value' => $config->get('external_service'),
    ];

    return parent::buildForm($form, $form_state);
  }

  public function submitForm(array &$form, FormStateInterface $form_state) {
    $this->config('plain_language.settings')
      ->set('api_endpoint', $form_state->getValue('api_endpoint'))
      ->set('readability_threshold', $form_state->getValue('readability_threshold'))
      ->set('max_sentence_length', $form_state->getValue('max_sentence_length'))
      ->set('check_passive_voice', $form_state->getValue('check_passive_voice'))
      ->set('enable_real_time', $form_state->getValue('enable_real_time'))
      ->set('external_service', $form_state->getValue('external_service'))
      ->save();

    parent::submitForm($form, $form_state);
  }

}