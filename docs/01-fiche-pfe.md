# Fiche PFE — ReservaQA

> Cette fiche constitue le cadrage initial. Les décisions métier acceptées et leur état d’implémentation sont suivis dans [les décisions métier](03-regles-a-valider.md) ; certaines questions mentionnées ci-dessous ont depuis été tranchées.

**Intitulé :** Conception, développement et assurance qualité d’une plateforme web de réservation en ligne  
**Dépôt envisagé :** `saadcha/reserva-qa` — nom proposé, dépôt pas encore créé  
**Durée proposée :** 16 semaines  
**Version :** adaptée pour Spring Boot, sans Docker

## 1. Contexte et problématique

De petites structures — cabinets, salles de sport ou espaces de coworking — gèrent parfois leurs rendez-vous par téléphone ou sur tableur, avec des risques de doubles réservations et d’oublis.

**Problématique :** comment concevoir une plateforme de réservation fiable et démontrer sa qualité par une démarche de test structurée et automatisée ?

## 2. Objectifs

- Construire une application web avec les rôles visiteur, client, prestataire et administrateur.
- Empêcher deux réservations actives qui se chevauchent pour un même prestataire, y compris en cas de demandes simultanées.
- Préparer et exécuter des tests unitaires, d’intégration, API, interface, performance et sécurité.
- Automatiser les vérifications avec GitHub Actions et préparer une démonstration reproductible.
- Documenter les résultats réels, les anomalies constatées, les corrections et les limites.

## 3. Périmètre

**Inclus :** inscription et authentification, services et tarifs, disponibilités et congés, recherche de créneaux, réservation, annulation et report, paiement simulé, notifications de démonstration, tableau de bord selon les priorités.

**Exclus :** paiement réel, application mobile native, comptabilité, données personnelles réelles et intégration bancaire. Aucun usage de Docker, Docker Compose ou Testcontainers n’est requis.

## 4. Acteurs

| Acteur | Actions principales |
|---|---|
| Visiteur | Consulter les services, créer un compte et se connecter. |
| Client | Rechercher un créneau, réserver, simuler un paiement, annuler ou reporter selon les règles, consulter son historique. |
| Prestataire | Gérer ses services, ses horaires et ses congés ; consulter et traiter les réservations qui lui appartiennent. |
| Administrateur | Gérer les utilisateurs et les rôles, consulter les données et les statistiques autorisées. |

## 5. Besoins fonctionnels

| ID | Besoin | Priorité |
|---|---|---|
| BF01 | Inscription, connexion et réinitialisation du mot de passe | Haute |
| BF02 | Gestion des rôles et permissions | Haute |
| BF03 | Gestion des services : nom, durée, prix | Haute |
| BF04 | Gestion des disponibilités et des congés | Haute |
| BF05 | Recherche de créneaux libres et réservation | Haute |
| BF06 | Annulation et report avec respect du délai minimal | Haute |
| BF07 | Paiement simulé | Moyenne |
| BF08 | Notifications et rappels de démonstration | Moyenne |
| BF09 | Tableau de bord et statistiques | Basse |

## 6. Règles de gestion initiales

1. Un prestataire ne peut pas avoir deux réservations actives qui se chevauchent, même si les requêtes arrivent simultanément. La contrainte doit être garantie côté serveur et base de données, pas seulement dans l’interface.
2. Une réservation est interdite dans le passé ou pendant un congé du prestataire.
3. L’annulation par le client est refusée à moins de 24 heures du rendez-vous.
4. Une réservation non payée expire après 15 minutes ; son créneau est alors libéré.
5. Statuts envisagés : **en attente, confirmée, terminée, annulée et expirée**.
6. Le paiement est exclusivement simulé : aucun numéro de carte ni argent réel.
7. Un utilisateur ne doit accéder qu’aux données et actions autorisées par son rôle et, lorsque nécessaire, par la propriété de la réservation.

**Décisions à valider avant implémentation :** fuseau horaire et changement d’heure ; comportement exactement à 24 h et à 15 min ; définition précise des statuts qui bloquent un créneau ; traitement d’un paiement reçu pendant l’expiration ; conditions du report ; effet d’un congé ajouté après réservation ; rôle exact de la confirmation du prestataire. Les critères d’acceptation et tests dépendront de ces décisions.

## 7. Exigences non fonctionnelles

| Critère | Objectif / méthode |
|---|---|
| Performance | Cible à mesurer : 95 % des requêtes API sous 500 ms avec 100 utilisateurs simultanés, sur scénarios et environnement documentés. Ce n’est pas un résultat acquis. |
| Sécurité | Mots de passe hachés, gestion des sessions ou jetons à définir, contrôle serveur des droits ; tests ciblés inspirés de l’OWASP Top 10, sans prétendre à une couverture exhaustive. |
| Ergonomie | Interface utilisable sur mobile et ordinateur, à vérifier sur les navigateurs retenus. |
| Maintenabilité | Cible de 80 % de couverture du code métier par JaCoCo ; ce pourcentage ne garantit pas à lui seul la qualité des tests. |
| Reproductibilité | Démarrage documenté sans Docker, versions précisées, migrations de base, jeux de données fictifs et CI reproductibles. |

## 8. Architecture et technologies proposées

| Partie | Choix |
|---|---|
| Interface | React, TypeScript, Vite |
| API | Java 21, Spring Boot, Spring Web, Spring Security, Spring Data JPA |
| Base | PostgreSQL installé localement, base de développement et base de test distinctes |
| Migrations | Flyway |
| Documentation API | OpenAPI / Swagger UI via springdoc-openapi |
| Tests Java | JUnit 5, Mockito, Spring Boot Test, JaCoCo |
| Tests API | Postman / Newman et RestAssured |
| Tests interface | Playwright ; Selenium Java peut être ajouté si le temps le permet |
| Performance et sécurité | k6 et OWASP ZAP installés localement ou sur un environnement dédié |
| CI / rapports | GitHub Actions, rapports de test JUnit / JaCoCo ; Allure en option |

**Entités initiales :** Utilisateur, Service, Disponibilité, Congé, Réservation, Paiement simulé et Notification.

**Protection contre les chevauchements :** étudier une contrainte PostgreSQL adaptée aux intervalles de temps et statuts actifs, en complément des transactions et validations applicatives. Tester la solution avec plusieurs connexions simultanées sur PostgreSQL : un test H2 seul ne suffit pas à valider ce comportement.

## 9. Environnement sans Docker

- Installer et documenter Java 21, Maven, Node.js, npm et PostgreSQL, avec leurs versions.
- Créer une base de développement et une **base de test séparée** avec un utilisateur de test disposant de droits limités. Ne jamais lancer de script de nettoyage sur la base de développement ou une base réelle.
- Appliquer les migrations Flyway et initialiser des données de démonstration fictives.
- Lancer l’API Spring Boot et React dans deux terminaux. Fournir un fichier d’exemple de configuration sans mot de passe réel ni secret dans Git.
- En CI, installer et démarrer PostgreSQL directement sur le runner, créer une base dédiée au job et lancer les migrations et les tests. Pas de conteneur de service.
- Pour les e-mails et la réinitialisation de mot de passe, utiliser un mode de développement simulé ; documenter clairement qu’aucun envoi réel n’est garanti. Ne pas publier de jetons, mots de passe ou données sensibles dans les preuves.
- La CI automatique est un objectif prioritaire. Un déploiement automatique hors Docker nécessite une cible et des accès validés ; à défaut, le documenter comme perspective plutôt que comme acquis.

## 10. Stratégie de test

| Niveau | Cible | Outils et environnement |
|---|---|---|
| Unitaire | Règles, validations, transitions de statut | JUnit 5, Mockito ; horloge injectable pour les limites temporelles |
| Intégration | API + PostgreSQL, migrations, transactions, concurrence | Spring Boot Test ; base PostgreSQL de test isolée, sans Testcontainers |
| API | Contrats, codes d’erreur, droits, cas négatifs | Postman / Newman et RestAssured |
| E2E | Parcours inscription, recherche, réservation, annulation | Playwright, données et environnement isolés |
| Performance | Recherche et réservation sous charge | k6 ; configuration, durée et résultats à documenter |
| Sécurité | Contrôle d’accès et analyse ciblée | Tests API et OWASP ZAP, uniquement sur l’environnement de test autorisé |
| Manuel | Cas nominaux, limites, exploratoire et ergonomie | Cas de test, preuves et rapports d’anomalies réels |

**Critères de sortie proposés :** scénarios critiques applicables exécutés avec succès ; aucune anomalie bloquante ou majeure ouverte sans décision documentée ; tests de régression et CI vérifiés sur la version candidate ; objectifs de performance mesurés ou écarts justifiés ; risques résiduels consignés. Ces critères sont des objectifs, pas des résultats déjà obtenus.

## 11. Exemples de cas de test

| ID | Scénario | Résultat attendu |
|---|---|---|
| CT01 | Deux clients réservent simultanément des créneaux qui se chevauchent pour le même prestataire | Une réservation acceptée ; l’autre refusée avec une réponse de conflit documentée, par exemple HTTP 409. |
| CT02 | Le client tente d’annuler 23 h avant le rendez-vous | Refus avec message explicite, réservation inchangée. |
| CT03 | Un client tente de consulter la réservation d’un autre client | Accès refusé ; 403 ou 404 selon le contrat de sécurité retenu, sans fuite de données. |
| CT04 | Paiement non effectué au-delà du délai retenu | Réservation expirée et créneau libéré ; vérifier les limites exactes après décision métier. |
| CT05 | Réservation pendant un congé ou dans le passé | Refus sans création de réservation. |
| CT06 | Même demande soumise deux fois | Aucun doublon ; comportement précis à définir selon la stratégie d’idempotence. |

## 12. Planning indicatif — 16 semaines

| Semaines | Phase | Livrables |
|---|---|---|
| 1–2 | Analyse et conception | Cahier des charges, règles et questions ouvertes, UML, maquettes, stratégie et plan de test. |
| 3–4 | Socle et authentification | Dépôt, configuration locale sans Docker, PostgreSQL, migrations, CI initiale, BF01 et BF02. |
| 5–6 | Services et disponibilités | BF03 et BF04, tests unitaires, intégration et API. |
| 7–8 | Réservation | BF05 et BF06, protection des chevauchements, tests concurrents sur PostgreSQL. |
| 9–10 | Paiement et notifications | BF07 et BF08 simulés, tests métier, limites temporelles. |
| 11–12 | Tableau de bord et E2E | BF09 si capacité suffisante, parcours Playwright et campagne manuelle. |
| 13–14 | Performance et sécurité | Campagnes k6 et ZAP sur environnement autorisé, rapports, corrections et non-régression. |
| 15–16 | Finalisation | Bilan QA, risques résiduels, README, rapport PFE, démonstration et soutenance. |

Méthode proposée : sprints de deux semaines et suivi GitHub Projects si utile. Les tests sont préparés et exécutés au fil des fonctionnalités.

## 13. Livrables

- Code source et instructions d’installation sans Docker, disponibles sur GitHub une fois le dépôt créé.
- Diagrammes de cas d’utilisation, classes et séquences ; architecture et documentation API.
- Plan et stratégie de test, cas de test, jeux de données fictifs et matrice de traçabilité.
- Suites automatisées, rapports CI, exécutions manuelles, anomalies réelles et preuves.
- Rapports de performance et de sécurité précisant environnement, outils et limites.
- Rapport PFE, bilan, démonstration et présentation de soutenance.

## 14. Risques et mesures

| Risque | Mesure |
|---|---|
| Périmètre trop large pour 16 semaines | Livrer en premier les priorités hautes ; tableau de bord et outils optionnels ensuite. |
| Double réservation en concurrence | Contrainte et transactions côté PostgreSQL ; tests avec plusieurs connexions sur la vraie base de test. |
| Erreurs d’installation locale | Versions épinglées, scripts sûrs et README détaillé sans Docker. |
| Données de test polluées ou effacées | Bases séparées, compte de test limité, scripts de réinitialisation vérifiant la cible. |
| Tests E2E instables | Données isolées, attentes explicites, sélecteurs dédiés et preuves d’échec. |
| Notifications ou paiement confondus avec des services réels | Marquer clairement les modes simulés et ne jamais utiliser de données sensibles. |
| Objectifs de performance non atteints | Mesurer tôt, documenter l’environnement et ajuster ou justifier les écarts. |

## 15. Structure proposée du dépôt

```text
reserva-qa/
├── backend/               # Spring Boot, migrations et tests Java
├── frontend/              # React / TypeScript
├── tests-api/             # Postman / Newman
├── tests-e2e/             # Playwright, ou dossier frontend/e2e
├── tests-performance/     # k6
├── docs/                  # conception, stratégie, plan, preuves
├── .github/workflows/     # CI sans conteneurs
└── README.md
```

**État de cette fiche : cadrage initial. Consulter le README et le backlog pour l’état réel du projet et les résultats vérifiés.**
