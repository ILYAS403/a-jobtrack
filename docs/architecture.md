# Architecture actuelle

```text
Angular frontend --HTTP--> Spring Boot API --SQL--> PostgreSQL
                                  |
                                  +--> Gmail OAuth (connexion prévue)
```

## Responsabilités

- **Angular** : affichage et suivi des candidatures.
- **Spring Boot** : API, logique métier et accès aux données.
- **PostgreSQL** : stockage des candidatures, emails et connexions Gmail.

Le chat IA et l'interface Electron sont mis de côté pour le moment.
