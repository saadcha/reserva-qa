# QA — Gestion des services prestataire

## Périmètre et règles

Créer, modifier et archiver ses services ; valider les champs, les droits et les réservations associées. Données fictives uniquement. L’archivage est logique : aucune suppression physique des réservations. Une réservation `PENDING` non expirée ou `CONFIRMED` dont la fin est future bloque la modification et l’archivage. La réservation et la modification du service sont sérialisées par verrou prestataire.

Préconditions : PostgreSQL et API démarrés, comptes fictifs disponibles ; base `reserva_test` exclusivement dédiée aux tests automatisés. Ne pas utiliser de données personnelles.

## Cas de test

| ID | Scénario | Résultat attendu | Preuve actuelle |
|---|---|---|---|
| SRV-01 | Prestataire crée un service (nom, 45 min, 199,50 MAD) | 201, service actif visible | Automatisé : `catalogueCreationModificationArchivageEtDroits` ; parcours navigateur ciblé |
| SRV-02 | Modifier un service sans réservation active future | Valeurs mises à jour | Automatisé et parcours navigateur ciblé |
| SRV-03 | Archiver un service sans réservation active future | 204 ; absent du catalogue et non réservable, ligne conservée | Automatisé et parcours navigateur ciblé |
| SRV-04 | Nom vide, durée nulle, prix négatif ou plus de deux décimales | 400, aucune création valide | Automatisé : `catalogueValidationEtProprietaire` |
| SRV-05 | Client appelle l’API prestataire ; prestataire sans CSRF | 403 dans les deux cas | Automatisé : `catalogueCreationModificationArchivageEtDroits` |
| SRV-06 | Un autre prestataire modifie/archive le service | 404, service inchangé | Automatisé : `catalogueValidationEtProprietaire` |
| SRV-07 | Modifier ou archiver avec réservation active future | 409, service et réservation conservés | Automatisé : `serviceActifProtegeEtHistoriqueConserve` |
| SRV-08 | Annuler la réservation puis archiver | Archivage possible ; réservation annulée conservée | Automatisé : `serviceActifProtegeEtHistoriqueConserve` |
| SRV-09 | Réservation et archivage simultanés | Un seul aboutit | Automatisé : `archivageEtReservationEnConcurrenceNeReussissentPasEnsemble` |
| SRV-10 | Vérifier limites nom 120/121 caractères, durée 1/1440/1441 et prix maximal | Valeurs limites autorisées, dépassements refusés | À exécuter |
| SRV-11 | Vérifier accessibilité clavier, messages et affichage mobile | Formulaire utilisable sans souris, messages compréhensibles | À exécuter |
| SRV-12 | Réservation confirmée passée puis modification du prix | Décision actuelle : modification permise ; durée de réservation conservée | À exécuter ; valeur historique du prix non figée |

## Exécution et limites

- Exécution locale de la suite complète : **21 tests backend réussis, 0 échec, 0 ignoré**, dont 19 tests PostgreSQL ; compilation frontend réussie.
- Vérification ponctuelle automatisée dans un navigateur : connexion prestataire, création, modification et archivage d’un service fictif. Donnée de vérification supprimée après le parcours. Ce script ponctuel n’est pas encore une suite E2E versionnée.
- Les résultats ci-dessus ne constituent pas une campagne manuelle exhaustive. Les cas indiqués « À exécuter » ne sont pas présentés comme réussis.
- L’application ne fige pas encore le nom ou le prix d’un service au moment de la réservation ; un historique tarifaire/facture est à concevoir avant tout usage réel. Paiement simulé uniquement.
