const { createRunOncePlugin, withAndroidManifest } = require('@expo/config-plugins');

function withGoogleMapsApiKey(config, options = {}) {
  return withAndroidManifest(config, (modConfig) => {
    const apiKey = options.apiKey ?? modConfig.extra?.googleMapsApiKey;
    if (!apiKey) {
      console.warn(
        'Google Maps API key is not configured. Set GOOGLE_MAPS_API_KEY before building Android.'
      );
      return modConfig;
    }

    const application = modConfig.modResults.manifest.application?.[0];
    if (!application) {
      return modConfig;
    }

    application['meta-data'] = application['meta-data'] ?? [];
    const existing = application['meta-data'].find(
      (entry) => entry.$?.['android:name'] === 'com.google.android.geo.API_KEY'
    );
    const metadata = {
      $: {
        'android:name': 'com.google.android.geo.API_KEY',
        'android:value': apiKey
      }
    };

    if (existing) {
      existing.$['android:value'] = apiKey;
    } else {
      application['meta-data'].push(metadata);
    }

    return modConfig;
  });
}

module.exports = createRunOncePlugin(withGoogleMapsApiKey, 'with-google-maps-api-key', '1.0.0');
