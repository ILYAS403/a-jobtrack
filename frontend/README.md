# Frontend Angular

Le frontend affiche les candidatures renvoyées par le backend sur `GET /api/applications`.

L’application est organisée par fonctionnalité : `features/applications` regroupe la page, le service d’accès à l’API et le modèle de candidature.

```powershell
npm install
npm start
```

L’application est disponible sur `http://localhost:4200`. Le proxy de développement redirige `/api` vers `http://localhost:8080`.
