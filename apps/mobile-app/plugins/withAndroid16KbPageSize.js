const { createRunOncePlugin, withGradleProperties } = require('@expo/config-plugins');

const DEFAULT_NDK_VERSION = '28.0.13004108';

function upsertGradleProperty(properties, key, value) {
  const existing = properties.find((item) => item.type === 'property' && item.key === key);

  if (existing) {
    existing.value = value;
    return properties;
  }

  properties.push({
    type: 'property',
    key,
    value,
  });

  return properties;
}

function withAndroid16KbPageSize(config, props = {}) {
  const ndkVersion = props.ndkVersion ?? DEFAULT_NDK_VERSION;

  return withGradleProperties(config, (config) => {
    config.modResults = upsertGradleProperty(config.modResults, 'ndkVersion', ndkVersion);
    return config;
  });
}

module.exports = createRunOncePlugin(
  withAndroid16KbPageSize,
  'with-android-16kb-page-size',
  '1.0.0'
);
