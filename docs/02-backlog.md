# Backlog initial et jalons

Statuts : À faire / En cours / Fait. Un élément Fait doit avoir une preuve vérifiable.

| ID | Priorité | Éléments | Statut |
|---|---|---|---|
| S0 | Haute | Cadrage initial, API de santé, interface de présentation, premier test | Fait : test API et compilation frontend réussis localement |
| S1 | Haute | Valider les règles principales : temps, chevauchement, expiration, paiement | Décisions validées ; critères détaillés et règles restantes à compléter |
| S2 | Haute | PostgreSQL local et base de test distincte, Flyway, documentation sans Docker | Première version vérifiée localement |
| S3 | Haute | Authentification, rôles, permissions et tests | Partiel : connexion fictive, rôles et CSRF ; inscription et récupération à faire |
| S4 | Haute | Gestion des services, horaires et congés | À faire |
| S5 | Critique | Recherche et réservation avec protection PostgreSQL contre les chevauchements | Partiel : réservation et concurrence vérifiées ; disponibilités et congés à faire |
| S6 | Haute | Annulation et report ; limites temporelles testées | À faire |
| S7 | Moyenne | Paiement et notifications simulés, expiration | Partiel : paiement fictif et expiration ; notifications à faire |
| S8 | Basse | Tableau de bord | À faire |
| S9 | Haute | Campagne manuelle, Postman / RestAssured, E2E, performance et sécurité | À faire |
| S10 | Haute | CI sans Docker, rapports, bilan, soutenance | Première CI sans Docker réussie : [run 48987582341](https://github.com/saadcha/reserva-qa/actions/runs/48987582341) ; rapports et bilan à faire |

Les règles principales sont validées ; les horaires, congés et autres questions ouvertes restent à préciser. Ne pas assimiler cette liste à des fonctionnalités déjà disponibles.
