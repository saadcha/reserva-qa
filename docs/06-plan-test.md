# Plan de test — ReservaQA

## Objectif et périmètre
Vérifier les parcours critiques d’une plateforme fictive : comptes, droits, services, horaires/congés, recherche, réservation concurrente, expiration, paiement simulé, annulation et report. Les notifications simulées en application sont incluses ; les notifications réelles, le paiement réel et l’homologation production sont hors périmètre.

## Environnements
- API Spring Boot / Java 21, PostgreSQL dédié, migrations Flyway ; frontend React/TypeScript.
- Base automatisée `reserva_test` distincte de `reserva_dev` ; données fictives `.test` uniquement.
- Profil `demo` réservé à une démonstration isolée. La récupération utilise une boîte fictive en mémoire consultable par un admin de démo : pas de courrier réel, pas une solution de production.
- Navigateur de référence pour la vérification ponctuelle : Chromium headless. Une suite Playwright API/E2E est versionnée. Des contrôles ciblés Chromium, Firefox et WebKit ont réussi en CI ; les tests sur appareils réels restent à faire.

## Risques et priorités
| Priorité | Risque | Contrôles |
|---|---|---|
| P0 | Chevauchement ou double réservation concurrente | Contrainte PostgreSQL, tests multi-threads et cas manuels |
| P0 | Accès non autorisé ou compte désactivé encore utilisable | Contrôles des rôles, CSRF, sessions révoquées, essais API |
| P1 | Perte de réservation au report, horaire/congé non respecté | Transaction, tests de conflit et d’indisponibilité |
| P1 | Erreur aux frontières d’expiration et d’annulation | Tests d’expiration, règle 24 h, scénarios limites à compléter |
| P1 | Archivage/désactivation pendant une réservation | Verrouillage, tests de concurrence et contrôle du statut |
| P2 | Échec de parcours, messages inadaptés ou affichage mobile | Vérifications navigateur, campagne manuelle à exécuter |

## Méthode et critères
- Tests backend JUnit/Spring avec PostgreSQL réel local ; compilation TypeScript ; contrôles ponctuels navigateur automatisés. CI GitHub sans Docker.
- Avant campagne : version identifiée, base fictive prête, comptes et services de test disponibles. Ne jamais capturer de mot de passe, code de récupération, cookie ou donnée personnelle.
- Un cas manuel n’est « réussi » qu’après exécution et comparaison documentée attendu/observé ; capture ou journal expurgé référencé si pertinent.
- Critère de sortie proposé : tous les P0 réussis, aucun défaut P0/P1 ouvert sans décision, P1 exécutés, résultats et limites documentés. **Ce critère n’est pas encore atteint.**
- Risques non couverts : charge, performance, sécurité offensive, envoi mail, architecture multi-instance, robustesse mobile et accessibilité complète.
