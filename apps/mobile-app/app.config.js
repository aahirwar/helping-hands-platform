const appJson = require('./app.json');

const googleMapsApiKey = process.env.GOOGLE_MAPS_API_KEY?.trim();

module.exports = {
  ...appJson,
  expo: {
    ...appJson.expo,
    extra: {
      ...appJson.expo.extra,
      googleMapsApiKey,
      eas: {
        ...appJson.expo.extra?.eas,
        projectId: process.env.EXPO_PROJECT_ID
      }
    },
    plugins: appJson.expo.plugins.map((plugin) =>
      plugin === './plugins/withGoogleMapsApiKey'
        ? ['./plugins/withGoogleMapsApiKey', { apiKey: googleMapsApiKey }]
        : plugin
    )
  }
};
