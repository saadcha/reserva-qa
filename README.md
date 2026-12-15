# ReservaQA — réservation de services et portfolio QA

ReservaQA est un projet fictif de réservation de services, réalisé pour pratiquer à la fois le développement web et la qualité logicielle. Il associe une interface React/TypeScript, une API Java/Spring Boot et une base PostgreSQL, **sans Docker**.

> Projet pédagogique, non destiné à la production. Les comptes, les services, les paiements et les e-mails sont fictifs. Aucun paiement ni e-mail réel n'est envoyé.

## Parcours et fonctionnalités

- **Client** : consulter le catalogue, rechercher un créneau, réserver, effectuer un paiement simulé, consulter ses réservations et notifications, annuler ou reporter selon les règles métier.
- **Prestataire** : modifier sa fiche publique, gérer ses services, ses horaires et ses congés, consulter ses rendez-vous.
- **Administrateur** : rechercher et activer/désactiver des comptes, superviser prestataires, services et réservations, archiver ou réactiver un service et annuler une réservation admissible.
- **Boîte d'e-mails simulés** : messages persistants propres à chaque destinataire, marquage comme lu et pagination. La récupération de mot de passe simulée utilise un mécanisme distinct disponible uniquement en profil démo.
- **Navigation par rôle** : `/espace/client`, `/espace/prestataire` et `/espace/administration`. Les permissions sont contrôlées côté serveur ; une adresse seule ne donne aucun droit.

### Quelques règles métier

Les dates sont stockées comme instants UTC et affichées en heure `Africa/Casablanca`. Une réservation en attente expire après 15 minutes ; le paiement simulé après expiration est refusé. Les réservations en attente et confirmées bloquent les créneaux ; PostgreSQL et les transactions protègent contre les chevauchements. L'annulation et le report respectent un délai minimal de 24 heures, avec conservation de l'ancien créneau si le report échoue. L'archivage d'un service ne supprime pas son historique.

Les détails et limites sont dans les [règles métier](docs/03-regles-a-valider.md) et la documentation [actions administrateur et rôles](docs/23-actions-pagination-roles.md).

## Technologies

| Couche | Technologies |
| --- | --- |
| Interface | React, TypeScript, Vite |
| API | Java 21, Spring Boot, Spring Security |
| Données | PostgreSQL, migrations Flyway, extension `btree_gist` |
| Tests et qualité | JUnit, Playwright, axe-core, scripts Python, GitHub Actions |

## Lancer en local sans Docker

### Prérequis

- Java **21** et Maven **3.9 ou plus** (`java -version` et `mvn -version` doivent indiquer Java 21).
- Node.js 20 ou version compatible, et npm.
- PostgreSQL installé et démarré, avec l'extension `btree_gist` disponible ; l'utilisateur de la base doit avoir le droit de l'installer.
- Git, pour cloner le dépôt.

Créer une base vide **réservée au projet** nommée `reserva_dev`, par exemple dans le Query Tool de pgAdmin :

```sql
CREATE DATABASE reserva_dev;
```

Adapter le port PostgreSQL, le compte et le mot de passe ci-dessous à son installation. Utiliser une base fictive, sans données personnelles. Les tables et migrations sont créées automatiquement au démarrage de l'API. Ne pas enregistrer son mot de passe dans le dépôt.

### Windows — invite de commandes (`cmd`)

Dans une première fenêtre, depuis le dossier du projet :

```cmd
cd backend
set "RESERVA_DB_URL=jdbc:postgresql://localhost:5432/reserva_dev"
set "RESERVA_DB_USER=postgres"
set "RESERVA_DB_PASSWORD=VOTRE_MOT_DE_PASSE_LOCAL"
set "SPRING_PROFILES_ACTIVE=demo"
mvn spring-boot:run
```

Remplacer `VOTRE_MOT_DE_PASSE_LOCAL`. Attendre `Started ReservaApplication` et garder la fenêtre ouverte. Si Maven utilise une autre version de Java, régler `JAVA_HOME` sur le dossier de Java 21 dans cette fenêtre.

Dans une deuxième invite de commandes, depuis le dossier du projet :

```cmd
cd frontend
npm ci
npm run dev -- --host 127.0.0.1
```

Ouvrir l'adresse `http://localhost:...` affichée par Vite. Arrêter chaque serveur avec `Ctrl+C`. Les variables `set` ne durent que pour la fenêtre courante.

### macOS / Linux — terminal

Dans un premier terminal, depuis le dossier du projet :

```sh
cd backend
export RESERVA_DB_URL='jdbc:postgresql://localhost:5432/reserva_dev'
export RESERVA_DB_USER='votre_utilisateur_local'
export RESERVA_DB_PASSWORD='votre_mot_de_passe_local'
export SPRING_PROFILES_ACTIVE=demo
mvn spring-boot:run
```

Dans un deuxième terminal, depuis le dossier du projet :

```sh
cd frontend
npm ci
npm run dev -- --host 127.0.0.1
```

L'interface utilise un proxy `/api` vers `http://127.0.0.1:8091` par défaut. `API_PROXY_TARGET` permet de modifier cette cible côté Vite si nécessaire.

### Comptes de démonstration

Ces comptes sont créés en profil `demo` sur une base neuve :

| Rôle | Adresse fictive | Mot de passe de démonstration |
| --- | --- | --- |
| Client | `client@example.test` | `DemoClient123!` |
| Prestataire | `prestataire@example.test` | `DemoPrestataire123!` |
| Administrateur | `admin@example.test` | `DemoAdmin123!` |

Ces identifiants sont volontairement publics et ne doivent jamais être utilisés pour des données réelles. Le profil démo et le serveur de développement ne doivent pas être exposés publiquement. Un jeu de scénarios supplémentaire peut être activé avec `RESERVA_DEMO_SCENARIOS=true` ; voir [scénarios et campagne](docs/22-scenarios-et-campagne.md).

## Démarche et portfolio QA

La démarche couvre l'analyse des règles, le plan de test, les cas positifs et négatifs, les tests automatisés et le suivi des anomalies :

- [Stratégie QA](docs/04-strategie-qa.md) et [plan de test](docs/06-plan-test.md).
- [Cas de campagne manuelle](docs/07-cas-campagne-manuelle.md) et [rapport / anomalies](docs/08-rapport-campagne-et-anomalies.md).
- [Preuves d'automatisation](docs/09-preuves-automatisation.md), [sécurité et performance](docs/13-approfondissement-qa.md).
- [Scénarios et campagne](docs/22-scenarios-et-campagne.md) et [grille appareils réels](docs/12-appareils-reels.md).

**Résultats et limites :** la [CI du commit `6cd407f`](https://github.com/saadcha/reserva-qa/actions/runs/49016116001) a réussi les vérifications React, Java/PostgreSQL, API, navigateur et scripts de sécurité/charge bornée. Sur son ordinateur Windows avec Microsoft Edge, l'utilisateur a signalé des résultats positifs pour les parcours principaux et les cas de refus proposés ; ce retour global n'est pas accompagné de captures ou de résultats détaillés par cas. Aucun essai sur téléphone ou tablette physique n'a été réalisé. Ces vérifications ne constituent ni une recette exhaustive ni une validation de production.

## Exécuter les tests

Les tests PostgreSQL et E2E écrivent des données : créer des bases **distinctes et jetables**, respectivement `reserva_test` et `reserva_e2e`. Ne jamais utiliser `reserva_dev` ni une base réelle. Les commandes suivantes utilisent un shell macOS/Linux ; sur Windows `cmd`, remplacer `export NOM='valeur'` par `set "NOM=valeur"`.

### Backend

```sh
cd backend
export RESERVA_TEST_DB_URL='jdbc:postgresql://localhost:5432/reserva_test'
export RESERVA_TEST_DB_USER='votre_utilisateur_local'
export RESERVA_TEST_DB_PASSWORD='votre_mot_de_passe_local'
mvn test
```

Sans `RESERVA_TEST_DB_URL`, les tests PostgreSQL sont **ignorés**. La CI vérifie qu'ils ne le sont pas.

### Interface et tests navigateur

```sh
cd frontend
npm ci
npm run build
```

Pour les tests E2E, compiler d'abord l'API (`cd backend && mvn -DskipTests package`), puis depuis `frontend` :

```sh
npx playwright install chromium firefox webkit
export RESERVA_E2E_DB_URL='jdbc:postgresql://127.0.0.1:5432/reserva_e2e'
export RESERVA_E2E_DB_USER='votre_utilisateur_local'
export RESERVA_E2E_DB_PASSWORD='votre_mot_de_passe_local'
npm run test:e2e
```

La configuration E2E accepte uniquement une base locale nommée `reserva_e2e` et démarre ses propres serveurs sur les ports 8092 et 5179. Les navigateurs peuvent nécessiter des dépendances système supplémentaires. La [CI](.github/workflows/ci.yml) installe PostgreSQL directement sur le runner, sans conteneur.

## Limites connues

- Paiement, notifications par e-mail et récupération de mot de passe simulés ; pas d'envoi réel.
- Pas de limitation de débit, de vérification d'adresse ni d'audit opérationnel complet ; le journal des actions administrateur réussies n'a pas encore d'interface de consultation.
- L'historique tarifaire de certaines réservations antérieures à la migration V6 est inconnu.
- Performances, sécurité, accessibilité et compatibilité mobile n'ont pas été validées exhaustivement ; pas d'essai sur appareil mobile physique.
- Configuration et comptes de démonstration inadaptés à un usage en production.

La [fiche du projet](docs/01-fiche-pfe.md), le [backlog](docs/02-backlog.md) et les autres documents du dossier [`docs/`](docs/) complètent cette présentation.
