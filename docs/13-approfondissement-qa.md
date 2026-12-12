# Approfondissement QA : API, accessibilité, performance et sécurité

## Périmètre réel

La campagne manuelle préparée dans `07-cas-campagne-manuelle.md` n’a pas été exécutée. Les nouveaux cas ont été choisis d’après les risques connus, **pas** d’après des résultats de campagne inventés. Toutes les exécutions ci-dessous ciblent exclusivement une base de test fictive locale `reserva_e2e`.

## Tests versionnés

- `frontend/tests/api-advanced.spec.js` : deux clients réservent simultanément ; une seule création ; droit d’annulation d’autrui refusé ; report vers créneau occupé refusé et ancien créneau conservé ; report valide, prix figé et annulation.
- `frontend/tests/reservation.spec.js` : parcours navigateur complété par le report et l’annulation, ainsi que les scénarios existants de paiement et de notification.
- `frontend/tests/a11y-extended.spec.js` : axe-core limité à WCAG 2 A / 2.1 A sur la section réservation, pour l’inscription et l’espace client. Les vérifications ne constituent pas une conformité WCAG ; contraste AA, lecteurs d’écran et l’ensemble des pages ne sont pas validés.
- Exécution locale ciblée des nouveaux tests et parcours associés : **4 tests Playwright réussis**. Les autres tests et navigateurs restent couverts par la CI.
- Appareils physiques : aucun appareil réel connecté. Grille à exécuter dans `12-appareils-reels.md` ; ne pas confondre émulation mobile et matériel réel.

## Sécurité ciblée

`qa/security_extended.py` : **15 contrôles réussis** sur l’API locale (droits client/admin/prestataire, authentification, CSRF, identifiant invalide ou inexistant, réponse d’identité sans mot de passe et deux en-têtes). Sortie expurgée : `qa/resultats-securite-cibles.json`. L’appartenance d’une réservation est également vérifiée dans le nouveau test API.

Ceci ne couvre ni toutes les catégories OWASP, ni l’audit des dépendances, les configurations de production, la résilience au brute force ou un test d’intrusion. Les mots de passe de démo sont publics et la récupération fictive ; ne pas exposer des données réelles.

## Performance par phases

`qa/performance_phases.py` : 3 phases en boucle fermée, plafonnées chacune à 5 secondes ou 1 200 requêtes, lecture seule. Mélange à parts égales : recherche à la minute, catalogue et horaires. Résultats bruts : `qa/resultats-performance-phases.json`.

| Concurrence | Requêtes | Durée | Erreurs HTTP | p50 | p95 |
|---:|---:|---:|---:|---:|---:|
| 2 | 1 200 | 3,53 s | 0 | 4,43 ms | 12,68 ms |
| 5 | 1 200 | 2,38 s | 0 | 7,16 ms | 21,64 ms |
| 10 | 1 200 | 2,15 s | 0 | 13,97 ms | 38,19 ms |

Environnement local partagé, base de test, trafic en boucle fermée et charge brève : mesures reproductibles mais **non représentatives d’une capacité de production**. Aucune cible métier n’étant convenue, il n’y a pas de conclusion de conformité ni de garantie de débit. Une vraie campagne nécessiterait jeux de données représentatifs, charge soutenue, objectifs et métriques serveur.

## Reproduction

Préparer le JAR et une base isolée comme dans le README, lancer l’API sur `127.0.0.1:8092` avec le profil `demo` et `reserva_e2e`, installer Python `requests`, puis exécuter `python3 qa/security_extended.py --confirm-e2e-db` et `python3 qa/performance_phases.py --confirm-e2e-db`. Ces scripts imposent localhost et demandent une confirmation, mais la confirmation reste sous la responsabilité de l’opérateur ; ne jamais cibler une base réelle.
