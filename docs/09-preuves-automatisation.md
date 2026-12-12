# Preuves d’exécution — synthèse technique

## Suite backend et build

- Exécution locale sur PostgreSQL `reserva_test` après ajout des notifications et tableaux de bord : **37 tests, 0 échec, 0 erreur, 0 ignoré**. La suite inclut 30 tests `PostgresBookingTest`, 4 tests `AccountIntegrationTest`, et 3 tests sans PostgreSQL.
- Sources reproductibles : `backend/src/test/java/ma/reservaqa/` ; rapports JUnit générés localement dans `backend/target/surefire-reports/` après `mvn test`. Les fichiers `target` sont générés, non versionnés.
- Compilation React/TypeScript locale : `cd frontend && npm run build` réussie.
- La CI `.github/workflows/ci.yml` exige que les tests PostgreSQL des deux classes soient exécutés sans tests ignorés. Résultat de chaque exécution consultable dans l’onglet Actions du dépôt.

## Vérifications navigateur ciblées

- Création, modification et archivage d’un service fictif dans l’espace prestataire : réussis dans Chromium headless.
- Inscription client fictive, désactivation/réactivation par l’admin, récupération fictive du mot de passe et reconnexion : réussies dans Chromium headless. Compte de vérification supprimé après le parcours.
- Nouvelle suite Playwright versionnée : **6 tests réussis en CI** sur base `reserva_e2e` : API, mobile/axe ciblé, Firefox, WebKit et deux parcours Chromium. [Run 48997157492](https://github.com/saadcha/reserva-qa/actions/runs/48997157492). Les essais Firefox/WebKit locaux n’étaient pas exploitables dans le sandbox ; la validation indiquée provient de la CI. Les anciens scripts ponctuels ne sont pas versionnés. Aucune de ces vérifications ne constitue une campagne manuelle ni une validation exhaustive.

## Reproduction

Suivre le README pour créer deux bases dédiées, définir les variables `RESERVA_TEST_DB_*`, puis lancer `mvn test` dans `backend` et `npm ci && npm run build` dans `frontend`. Pour Playwright, créer une troisième base locale jetable `reserva_e2e` et suivre les commandes du README. Si l’URL de la base de test n’est pas définie, les tests PostgreSQL sont ignorés : ne pas présenter ce résultat comme une exécution complète.
