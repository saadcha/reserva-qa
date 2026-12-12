# Backlog initial et jalons

Statuts : À faire / En cours / Fait. Un élément Fait doit avoir une preuve vérifiable.

| ID | Priorité | Éléments | Statut |
|---|---|---|---|
| S0 | Haute | Cadrage initial, API de santé, interface de présentation, premier test | Fait : test API et compilation frontend réussis localement |
| S1 | Haute | Valider les règles principales : temps, chevauchement, expiration, paiement | Décisions validées ; critères détaillés et règles restantes à compléter |
| S2 | Haute | PostgreSQL local et base de test distincte, Flyway, documentation sans Docker | Première version vérifiée localement |
| S3 | Haute | Authentification, rôles, permissions et tests | Partiel : inscription, connexion, changement de mot de passe et rôles ; récupération simulée uniquement, sécurité de production à faire |
| S4 | Haute | Gestion des services, horaires et congés | Implémenté : création, modification et archivage logique des services, horaires et congés ; réactivation à faire |
| S5 | Critique | Recherche et réservation avec protection PostgreSQL contre les chevauchements | Partiel : recherche par date sur grilles de 5, 15 ou 30 min et réservation avec concurrence vérifiées ; recherche hors grille à faire |
| S6 | Haute | Annulation et report ; limites temporelles testées | Implémentés et testés localement |
| S7 | Moyenne | Paiement et notifications simulés, expiration | Paiement fictif, expiration et notifications dans l’application implémentés ; pas de notification externe |
| S8 | Basse | Espace administrateur et tableau de bord | Partiel : comptes et tableaux de bord agrégés par rôle ; indicateurs avancés à définir |
| S9 | Haute | Campagne manuelle, Postman / RestAssured, E2E, performance et sécurité | Partiel : plan, cas, modèles de rapport, preuves automatisées et vérification navigateur ponctuelle ; API/E2E Playwright versionnés ; campagne manuelle complète à exécuter |
| S10 | Haute | CI sans Docker, rapports, bilan, soutenance | Première CI sans Docker réussie : [run 48987582341](https://github.com/saadcha/reserva-qa/actions/runs/48987582341) ; rapports et bilan à faire |

Les règles principales sont validées ; les questions ouvertes restantes restent à préciser. Ne pas assimiler cette liste à des fonctionnalités déjà disponibles.
