# Stratégie QA initiale — ReservaQA

Statut : stratégie initiale. Des essais manuels partiels ont ensuite été signalés par l’utilisateur ; voir le [rapport QA](08-rapport-campagne-et-anomalies.md).

## Risques prioritaires
- **P0 : double réservation** en cas de chevauchement et requêtes simultanées ; vérifier avec plusieurs connexions sur PostgreSQL et une base de test isolée.
- **P0 : droits** : un client ne doit pas consulter ou modifier les réservations d’autrui ; un prestataire ne doit pas agir sur un autre prestataire.
- **P1 : temps** : passée, congé, limite exacte d’annulation et expiration ; utiliser une horloge contrôlable et couvrir les frontières après validation métier.
- **P1 : cohérence** : annulation, report, paiement simulé, expiration, et disponibilité après échec ou concurrence.
- **P2 : parcours et disponibilité** : messages compréhensibles, mobile, indisponibilité API et reprise.

## Niveaux et preuves
JUnit et Mockito pour la logique métier ; Spring Boot Test et PostgreSQL pour transactions, migrations et concurrence ; RestAssured et Postman/Newman pour API et droits ; Playwright pour parcours critiques ; k6 et OWASP ZAP pour campagnes ultérieures sur environnement autorisé. Ajouter Selenium seulement si pertinent pour le temps disponible.

Distinguer les tests automatisés effectivement exécutés des cas prévus. Pour chaque test manuel : identifiant, version, préconditions, étapes, attendu, observé, résultat et preuve sans secrets. Rapporter les anomalies réellement observées sans les inventer.

## Cas initiaux à détailler
- QA-RES-001 : deux clients demandent un même créneau en parallèle ; une seule réservation active.
- QA-RES-002 : chevauchement partiel et réservations consécutives, selon règle validée.
- QA-SEC-001 : accès d’un client à la réservation d’autrui refusé côté API et interface.
- QA-TEMPS-001 : annulation avant, exactement à et après la limite retenue.
- QA-EXP-001 : expiration du paiement simulé et libération du créneau ; tester la course paiement/expiration.
- QA-ERR-001 : échec technique pendant l’écriture sans réservation partiellement enregistrée.

Plusieurs risques sont couverts par des tests automatisés. Voir les preuves dans `09-preuves-automatisation.md` ; la campagne manuelle reste à exécuter.
