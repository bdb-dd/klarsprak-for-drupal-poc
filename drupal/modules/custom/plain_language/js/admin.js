(function ($, Drupal) {
  'use strict';

  Drupal.behaviors.plainLanguageAdmin = {
    attach: function (context, settings) {
      $('#edit-external-service', context).once('plain-language-admin').on('change', function () {
        const $apiEndpoint = $('#edit-api-endpoint');
        const selectedService = $(this).val();
        
        if (selectedService === 'none') {
          $apiEndpoint.prop('disabled', true).val('');
        } else {
          $apiEndpoint.prop('disabled', false);
          
          if (selectedService === 'grammarly') {
            $apiEndpoint.attr('placeholder', 'https://api.grammarly.com/v1/analyze');
          } else {
            $apiEndpoint.attr('placeholder', 'https://your-api-endpoint.com/analyze');
          }
        }
      }).trigger('change');
      
      $('#edit-enable-real-time', context).once('plain-language-realtime').on('change', function () {
        if ($(this).is(':checked')) {
          Drupal.announce(Drupal.t('Real-time analysis may impact editor performance for long texts.'));
        }
      });
    }
  };

})(jQuery, Drupal);