/** Le frontend ne connaît que deux adresses : l'API Gateway et Keycloak. Jamais un microservice. */
export const environment = {
  gatewayUrl: 'http://localhost:8090',
  keycloak: {
    url: 'http://localhost:8099',
    realm: 'OralTrainRealm',
    clientId: 'oraltrain-web',
  },
};
