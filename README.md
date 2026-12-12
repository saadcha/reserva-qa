# ReservaQA — projet PFE Dev + QA

Projet fictif de plateforme de réservation, prévu sur 16 semaines. Stack retenue : React / TypeScript, API Java 21 / Spring Boot et PostgreSQL. **Sans Docker.**

## État réel du projet

Démarrage : cadrage et socle technique. L’interface actuelle est une présentation du projet et non une application de réservation utilisable. L’API propose uniquement `GET /api/health`. Les comptes, les services, les réservations, PostgreSQL, l’authentification et les tests métier ne sont pas encore implémentés. Aucun résultat manuel n’est revendiqué. Toutes les données à venir doivent être fictives.

## Démarrage local du socle

Prérequis : Java 21, Maven 3.9+, Node.js 20 et npm. PostgreSQL sera ajouté dans une étape ultérieure ; il n’est pas nécessaire pour ce socle.

```sh
cd backend
mvn spring-boot:run
```
Dans un autre terminal :
```sh
cd frontend
npm ci
npm run dev
```
Ouvrir l’URL Vite affichée. Le proxy Vite transmet `/api` à l’API sur le port 8091 ; `API_PROXY_TARGET` peut être défini côté serveur Vite. Vérifier l’API : `curl http://localhost:8091/api/health`.

## Vérifications

`cd backend && mvn test` : premier test HTTP du socle. `cd frontend && npm ci && npm run build` : vérification TypeScript et compilation. Les tests réels et leurs résultats seront documentés au fur et à mesure.

## Cadrage

- [Fiche PFE adaptée](docs/01-fiche-pfe.md)
- [Backlog et jalons](docs/02-backlog.md)
- [Règles à valider](docs/03-regles-a-valider.md)
- [Stratégie QA initiale](docs/04-strategie-qa.md)

Ce dépôt n’a pas encore été publié sur GitHub. Aucune réservation, paiement, notification ou protection de concurrence n’est encore fournie.
