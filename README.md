# ReservaQA — projet PFE Dev + QA

Projet fictif de plateforme de réservation. Stack retenue : React / TypeScript, API Java 21 / Spring Boot et PostgreSQL. **Sans Docker.** Le projet est en construction ; ce n’est pas une application de production.

## Fonctionnalités implémentées

- Inscription client/prestataire, connexion par session, changement de mot de passe et protection CSRF. L’administrateur peut activer/désactiver les comptes sans réservation active future.
- Récupération du mot de passe **simulée uniquement en profil demo** : code à usage unique (30 min) accessible dans une boîte fictive en mémoire à l’administrateur de démonstration, sans envoi réel. Ce mécanisme n’est pas destiné à la production.
- Nom du service et prix MAD figés lors de chaque nouvelle réservation ; ceux des réservations antérieures à la migration V6 sont inconnus et affichés comme tels.
- Création d’une réservation en attente, expiration après 15 minutes, paiement **simulé**, confirmation automatique et liste des réservations du client.
- Dates stockées comme instants, saisie et affichage en `Africa/Casablanca` ; les heures locales ambiguës ou inexistantes sont refusées.
- Prévention des chevauchements par contrainte d’exclusion PostgreSQL (`btree_gist`, intervalles `[début, fin)`), contrôlée aussi lors de demandes simultanées.
- Expiration vérifiée par tâche planifiée, avant réservation et paiement, et lors de la consultation ; les écritures paiement / expiration reposent sur le verrouillage des lignes et l’horloge PostgreSQL.

- Création, modification, archivage logique et réactivation des services par leur prestataire ; modification et archivage refusés si une réservation active future en dépend.
- Horaires hebdomadaires et congés gérés par le prestataire et contrôlés à la réservation ; congé conflictuel refusé.
- Recherche indicative par date, pour les 90 prochains jours : départs proposés toutes les 1, 5, 15 ou 30 minutes, après vérification des horaires, congés et réservations actives. La disponibilité est revérifiée au moment de réserver.
- Notifications simulées en application pour le client et le prestataire à la création, confirmation, expiration, annulation et au report ; marquage comme lues. Aucun e-mail ni SMS envoyé.
- Tableau de bord adapté au rôle : réservations, services actifs et, pour l’administrateur, comptes actifs. Actualisation manuelle ; seuls les 100 messages les plus récents sont affichés.
- Annulation et report transactionnel : délai de 24 h, contrôle du nouveau créneau et conservation de l’ancien si le report échoue.

**Pas encore disponibles :** récupération par e-mail réel, recherche hors grilles proposées, notifications externes, paiement réel, clés d’idempotence, audit complet et campagne manuelle. Voir [les décisions métier](docs/03-regles-a-valider.md).

## Lancer sans Docker

Prérequis : Java 21, Maven 3.9+, Node.js 20, npm et PostgreSQL avec l’extension `btree_gist` disponible. Créer deux bases vides distinctes **réservées à ce projet**, `reserva_dev` et `reserva_test`, et un utilisateur dédié. Le propriétaire de chaque base doit avoir les droits requis pour la migration initiale et l’installation de l’extension PostgreSQL `btree_gist`. Ne pas utiliser de base réelle. Éviter de versionner les mots de passe.

Exemple après création de `reserva_dev` sur un PostgreSQL local :

```sh
cd backend
export RESERVA_DB_URL='jdbc:postgresql://localhost:5432/reserva_dev'
export RESERVA_DB_USER='votre_utilisateur_local'
export RESERVA_DB_PASSWORD='votre_mot_de_passe_local'
export SPRING_PROFILES_ACTIVE=demo
mvn spring-boot:run
```

Dans un autre terminal :

```sh
cd frontend
npm ci
npm run dev
```

Ouvrir l’adresse affichée par Vite. Le proxy `/api` cible par défaut le port 8091 ; `API_PROXY_TARGET` peut le changer **côté serveur Vite**. L’API crée automatiquement les tables via Flyway sur une base vide. Pour la démo uniquement : `client@example.test` / `DemoClient123!`. Compte prestataire : `prestataire@example.test` / `DemoPrestataire123!`. Compte administrateur : `admin@example.test` / `DemoAdmin123!`. Ces identifiants publics et le profil `demo` ne doivent jamais servir à une application réelle ou à une base contenant des données personnelles.

## Tests

```sh
cd backend
export RESERVA_TEST_DB_URL='jdbc:postgresql://localhost:5432/reserva_test'
export RESERVA_TEST_DB_USER='votre_utilisateur_de_test'
export RESERVA_TEST_DB_PASSWORD='votre_mot_de_passe_de_test'
mvn test
```

Les tests PostgreSQL ne démarrent que si `RESERVA_TEST_DB_URL` est définie et le nom de la base est **exactement** `reserva_test`. Ils créent des données fictives dans cette base : ne jamais l’utiliser pour autre chose. Sans cette variable, ils sont **ignorés**, et seuls les tests sans PostgreSQL peuvent réussir. La CI vérifie explicitement qu’ils ne sont pas ignorés.

`cd frontend && npm ci && npm run build` vérifie TypeScript et compile React. Les tests couvrent notamment la concurrence, les chevauchements partiels, l’expiration, un paiement tardif, la conversion horaire, les droits et le CSRF. Ils ne couvrent pas encore tous les cas, les charges élevées, toutes les pannes ni un déploiement multi-instance. Une vérification ciblée en navigateur a couvert réservation, report, annulation et ajout/suppression de congé ; elle ne constitue pas une campagne QA manuelle exhaustive. Localement : 37 tests backend réussis, dont 34 PostgreSQL, et compilation frontend réussie. Le parcours recherche, sélection et réservation a aussi été vérifié ponctuellement dans le navigateur.

### Tests API et E2E Playwright

Créer une **troisième base distincte et jetable**, locale, nommée exactement `reserva_e2e`. Les tests écrivent des données fictives et démarrent une API en profil `demo` et un serveur Vite sur les ports 8092 et 5179 ; ne jamais les lancer sur des données réelles.

```sh
cd backend && mvn -DskipTests package && cd ../frontend
npm ci
npx playwright install chromium firefox webkit
export RESERVA_E2E_DB_URL='jdbc:postgresql://127.0.0.1:5432/reserva_e2e'
export RESERVA_E2E_DB_USER='votre_utilisateur_de_test'
export RESERVA_E2E_DB_PASSWORD='votre_mot_de_passe_de_test'
npm run test:e2e
```

Le compte PostgreSQL doit pouvoir installer `btree_gist`. La configuration refuse les URL autres qu’une base `reserva_e2e` sur localhost. Les tests Playwright vérifient des appels API, des parcours navigateur, un contrôle mobile et une analyse d’accessibilité ciblée ; ils ne remplacent pas une campagne manuelle.

## Documentation

- [Fiche PFE adaptée](docs/01-fiche-pfe.md)
- [Backlog](docs/02-backlog.md)
- [Décisions métier et éléments non implémentés](docs/03-regles-a-valider.md)
- [Stratégie QA initiale](docs/04-strategie-qa.md)
- [Cas et résultats QA — services prestataire](docs/05-qa-services.md)
- [Cas QA — notifications, tableau de bord et recherche](docs/10-qa-notifications-dashboard.md)
- [Vérifications sécurité et performance](docs/11-securite-performance.md) et [approfondissement QA](docs/13-approfondissement-qa.md)
- [Grille appareils réels à exécuter](docs/12-appareils-reels.md)
- [Plan de test](docs/06-plan-test.md) et [campagne manuelle à exécuter](docs/07-cas-campagne-manuelle.md)
- [Rapport et modèle d’anomalie](docs/08-rapport-campagne-et-anomalies.md) ; [preuves d’automatisation](docs/09-preuves-automatisation.md)

La CI est définie dans `.github/workflows/ci.yml` avec PostgreSQL installé sur le runner et aucun conteneur. La CI exécute les tests backend, le build et la suite API/E2E Playwright sur une base dédiée. Le dépôt est privé pour le moment. Ces résultats ne constituent pas une campagne QA manuelle.

## Limites de sécurité de la démonstration

La boîte fictive de récupération n’existe que sous profil `demo` et disparaît au redémarrage ; elle ne remplace pas un système d’envoi réel. Les comptes de démo sont publics. Aucune limitation de débit ni vérification d’adresse, journal d’audit complet ou protection opérationnelle de production ne sont fournis. Ne pas exposer cette instance à des données ou utilisateurs réels.
