# Application web OralTrain (Angular 18)

- `npm install` puis `npm start` : http://localhost:4200
- `npm run build` : fichiers de production dans `dist/`
- `npm test` : tests unitaires (Karma, il faut Chrome ou définir `CHROME_BIN`)

L'application appelle uniquement l'API Gateway (`http://localhost:8090`) et Keycloak (`http://localhost:8099`), adresses définies dans `src/environments/environment.ts`.
