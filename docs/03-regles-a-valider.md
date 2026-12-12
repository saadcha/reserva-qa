# Décisions métier ReservaQA

Les décisions ci-dessous ont été validées pour la conception. **Validé ne signifie pas déjà implémenté** : l’état de chaque règle est indiqué.

| Règle | Décision | État |
|---|---|---|
| Dates | Instants stockés en UTC ; saisie et affichage en `Africa/Casablanca`. Une heure locale ambiguë ou inexistante est refusée. | Implémenté pour réservation / affichage. |
| Annulation | Autorisée à 24 h pile ; refusée en dessous. | À développer et tester. |
| Expiration | Une réservation non payée expire à 15 min pile. | Implémenté : horloge PostgreSQL, tâche toutes les 30 s et contrôle avant réservation, paiement et liste des réservations. La tâche seule n’est pas instantanée. |
| Créneaux bloqués | `PENDING` et `CONFIRMED` bloquent ; intervalles `[début, fin)` pour permettre deux rendez-vous consécutifs. | Implémenté par contrainte d’exclusion PostgreSQL. |
| Paiement | Paiement arrivé après expiration refusé ; paiement fictif accepté confirme automatiquement sans validation du prestataire. | Implémenté comme transition simulée, sans transaction financière ni fournisseur de paiement. |
| Report | Même règle des 24 h ; l’ancien créneau reste réservé si le nouveau n’est pas validé. | À développer transactionnellement et tester. |
| Congé | Refuser un congé qui chevauche une réservation existante non traitée. | À préciser pour chaque statut, puis développer et tester. |
| Droits | Chaque client ne voit que ses propres réservations et seul un client peut réserver / payer. | Première version implémentée et partiellement testée. |

## Autres éléments encore ouverts

- Définir horaires, jours de disponibilité et congés du prestataire ; le premier service n’applique **aucune contrainte de disponibilité/congé**. Ne pas considérer les créneaux présents comme vérifiés.
- Inscription, réinitialisation de mot de passe et administration des utilisateurs restent à construire ; les comptes actuels sont des comptes fictifs initialisés seulement avec le profil `demo`.
- Définir délai d’expiration de session, gestion des comptes et sécurité pour une éventuelle cible non locale. Le socle utilise des sessions HTTP et CSRF, pas JWT.
- Définir les notifications simulées et la gestion des données ; aucune donnée réelle.
- Définir le traitement des répétitions : pas de clé d’idempotence actuellement, un second appel peut recevoir 409. En cas de réponse perdue, consulter ses réservations avant de réessayer.
