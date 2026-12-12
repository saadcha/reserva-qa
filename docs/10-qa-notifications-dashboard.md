# QA — Notifications, tableau de bord et recherche

| ID | Scénario | Preuve réalisée / limite |
|---|---|---|
| NOT-01 | Création, confirmation, report et annulation génèrent des notifications client et prestataire | Test PostgreSQL `notificationsTransactionnellesEtPrivees` réussi localement |
| NOT-02 | Réservation refusée ne génère pas de notification ; expiration génère l’événement | Test PostgreSQL `echecReservationNeCreePasNotificationEtExpirationNotifie` réussi localement |
| NOT-03 | Un autre utilisateur ne peut pas marquer une notification comme lue ; CSRF requis | Tests PostgreSQL d’API et Playwright API réussis localement |
| DASH-01 | Compteurs limités aux réservations de l’utilisateur ; accès anonyme refusé | Test PostgreSQL `tableauDeBordIsoleParUtilisateurEtProtege` réussi localement |
| SEARCH-01 | Pas 5, 15, 30 minutes ; pas inconnu refusé | Test PostgreSQL `recherchePasVariableEtValidationHttp` et Playwright API réussis localement |
| SEARCH-02 | Heure locale ambiguë ou inexistante à Casablanca | Test unitaire `heuresLocalesAmbiguesOuInexistantesRefusees` réussi localement |
| E2E-01 | Inscription, recherche, réservation, paiement fictif et lecture notification | Test Playwright navigateur versionné réussi localement |
| E2E-02 | Espaces prestataire et administrateur avec tableaux de bord | Test Playwright navigateur versionné réussi localement |
| MAN-UI | Accessibilité, mobile et multi-navigateurs | Non exécuté |

Les notifications sont enregistrées transactionnellement dans PostgreSQL et ne sont pas envoyées par e-mail/SMS. Les anciennes réservations avant V5 ne déclenchent pas d’événement rétroactif. Le tableau s’actualise à la demande ; les notifications affichées sont limitées aux 100 plus récentes. Les tests ne constituent pas une campagne manuelle exhaustive.
