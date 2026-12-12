# Rapport QA et suivi des anomalies

## État actuel

- Campagne manuelle : **non exécutée** ; les scénarios sont préparés dans `07-cas-campagne-manuelle.md`.
- Automatisation locale : voir `09-preuves-automatisation.md` et les fichiers de tests versionnés.
- Anomalie fonctionnelle confirmée QA-API-001 : corrigée et retestée ; aucune autre anomalie ouverte consignée à ce stade. Cela ne signifie pas que le produit est exempt de bugs.
- Limites connues : récupération fictive seulement en profil démo ; boîte en mémoire perdue au redémarrage ; pas de limitation de débit, pas de courrier réel, historique tarifaire inconnu pour les anciennes réservations, pas d’audit complet. Ces limites ne sont pas des rapports de bugs inventés.

## Modèle de rapport de campagne

- Version / commit :
- Période et environnement :
- Nombre de cas prévus / exécutés / réussis / échoués / bloqués / non exécutés :
- Défauts ouverts par sévérité et décisions :
- Éléments non testés et risques résiduels :
- Conclusion et recommandation :
- Liens vers preuves expurgées :

## Modèle de rapport d’anomalie

- ID et titre :
- Version, environnement et préconditions :
- Étapes pour reproduire :
- Résultat attendu :
- Résultat observé :
- Sévérité / priorité / statut :
- Preuve expurgée (capture, réponse API, log sans secret) :
- Contournement et retest :

## Anomalie réelle QA-API-001 — erreur métier masquée en HTTP 401

- **Statut : corrigée et retestée localement.** Sévérité : moyenne (retour API trompeur).
- Préconditions : API réelle sur base fictive, utilisateur non connecté avec jeton CSRF valide.
- Étapes : envoyer `POST /api/auth/register` avec un rôle `ADMIN`, interdit à l’inscription publique.
- Attendu : réponse 400 indiquant une demande invalide, sans création de compte.
- Observé avant correction : 401, car la redirection interne vers `/error` était elle-même soumise à l’authentification. Le rejet empêchait bien la création, mais le code HTTP était trompeur.
- Correction : autoriser le chemin de traitement générique `/error` sans exposer le message d’erreur interne ; la protection des routes métier demeure en place.
- Retest : script `qa/smoke_perf_security.py` : 400 pour l’auto-inscription admin, et accès admin anonyme toujours 401. Un test API Playwright de non-régression a été ajouté.

## Incident d’automatisation — attendu CSRF obsolète

Après correction de QA-API-001, le premier [run CI 48996882507](https://github.com/saadcha/reserva-qa/actions/runs/48996882507) échouait : le test attendait 401 pour une connexion sans CSRF alors que le bon retour est désormais 403. Attendu corrigé ; [run 48997157492](https://github.com/saadcha/reserva-qa/actions/runs/48997157492) réussi. Il s’agissait d’un test à mettre à jour, pas d’un nouveau défaut fonctionnel.
