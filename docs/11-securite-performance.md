# Vérifications ciblées : performance et sécurité

## Environnement et limites

Exécution sur l’API locale `127.0.0.1:8092`, profil `demo`, base PostgreSQL jetable `reserva_e2e`, données fictives. Script : `qa/smoke_perf_security.py` ; sortie brute expurgée : `qa/resultats-smoke.json`. Aucune cible externe n’a été testée. Le script refuse de démarrer sans confirmation explicite et ne cible que cette adresse locale.

## Sécurité — contrôles effectués

Sept contrôles HTTP ciblés réussis : accès anonyme à l’administration et au tableau de bord refusés ; auto-inscription en administrateur refusée ; connexion du client de test ; accès client à l’administration et à la boîte fictive refusés ; écriture sans jeton CSRF refusée. Le contrôle d’appartenance des notifications, les changements de session et la concurrence sont aussi couverts par les tests backend.

Il s’agit d’un **smoke test**, pas d’un audit OWASP complet ni d’un test d’intrusion. Pas de scan actif automatisé externe, pas de certification de sécurité. La démo conserve notamment des identifiants publics, une récupération fictive et aucune limitation de débit.

## Performance — mesure ponctuelle

Recherche de créneaux sur grille d’une minute : 60 requêtes HTTP, 4 travailleurs, **0 erreur**, médiane **22,29 ms**, p95 **136,19 ms**, maximum **147,65 ms** dans cet environnement local. Aucune cible de performance formelle n’a été définie : ces chiffres ne sont ni une garantie, ni un résultat de charge soutenue, ni une estimation de capacité de production. Charge concurrente faible, machine partagée, cache et état des données influencent le résultat.

Reproduction : préparer et compiler le projet, démarrer l’API de démo sur 8092 avec une base locale isolée nommée `reserva_e2e`, installer `requests` pour Python, puis `python3 qa/smoke_perf_security.py --confirm-e2e-db`. Ne pas exécuter sur une application ou des données réelles.
