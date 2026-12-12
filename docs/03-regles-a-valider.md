# Décisions métier ReservaQA

Les décisions ci-dessous ont été validées pour la conception. **Validé ne signifie pas déjà implémenté** : l’état de chaque règle est indiqué.

| Règle | Décision | État |
|---|---|---|
| Dates | Instants stockés en UTC ; saisie et affichage en `Africa/Casablanca`. Une heure locale ambiguë ou inexistante est refusée. | Implémenté pour réservation / affichage. |
| Annulation | Autorisée à 24 h pile ; refusée en dessous. | Implémenté et testé localement. |
| Expiration | Une réservation non payée expire à 15 min pile. | Implémenté : horloge PostgreSQL, tâche toutes les 30 s et contrôle avant réservation, paiement et liste des réservations. La tâche seule n’est pas instantanée. |
| Créneaux bloqués | `PENDING` et `CONFIRMED` bloquent ; intervalles `[début, fin)` pour permettre deux rendez-vous consécutifs. | Implémenté par contrainte d’exclusion PostgreSQL. |
| Paiement | Paiement arrivé après expiration refusé ; paiement fictif accepté confirme automatiquement sans validation du prestataire. | Implémenté comme transition simulée, sans transaction financière ni fournisseur de paiement. |
| Report | Même règle des 24 h ; l’ancien créneau reste réservé si le nouveau n’est pas validé. | Implémenté transactionnellement et testé localement ; le nouveau rendez-vous doit lui aussi être à au moins 24 h. |
| Congé | Refuser un congé qui chevauche une réservation existante non traitée. | Implémenté et testé localement pour les réservations PENDING non expirées et CONFIRMED. |
| Catalogue | Un prestataire ne gère que ses services. Une réservation active future empêche modification ou archivage ; archivage logique avec réactivation par le propriétaire. | Implémenté et testé localement. |
| Droits | Chaque client ne voit que ses propres réservations et seul un client peut réserver / payer. | Première version implémentée et partiellement testée. |

## Autres éléments encore ouverts

- La recherche par date propose les départs sur des grilles au choix de 1, 5, 15 ou 30 minutes, pour aujourd’hui à 90 jours inclus ; d’autres départs peuvent être réservables par saisie libre. Les résultats sont indicatifs et revérifiés à la réservation. Les horaires traversant minuit ou un changement de décalage ne sont pas pris en charge.
- L’inscription client/prestataire et l’administration de l’activation sont implémentées. La récupération est une simulation limitée au profil `demo`, avec code à usage unique de 30 minutes ; aucun e-mail réel, boîte en mémoire non pérenne. Les comptes de démonstration ne sont créés que sous ce profil.
- Définir délai d’expiration de session, limitation de débit, vérification d’adresse et sécurité pour une éventuelle cible non locale. Le socle utilise des sessions HTTP et CSRF, pas JWT.
- Le nom et le prix sont figés pour les nouvelles réservations à partir de V6. Les valeurs antérieures à V6 sont inconnues et non reconstituées. Pas de facture ni de transaction financière.
- Notifications simulées en application : création, confirmation, expiration, annulation et report, pour le client et le prestataire. Pas d’e-mail ni SMS. Les événements antérieurs à la migration V5 ne sont pas reconstitués ; définir la conservation des données avant tout usage non fictif.
- Définir le traitement des répétitions : pas de clé d’idempotence actuellement, un second appel peut recevoir 409. En cas de réponse perdue, consulter ses réservations avant de réessayer.
