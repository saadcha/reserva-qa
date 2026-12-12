# Espaces client, prestataire et administration

## Ajouts
- Client : filtre des réservations par statut, en complément du parcours existant réservation, paiement fictif, annulation et report.
- Prestataire : modification de son nom public, de sa ville et de sa présentation ; catégorie et description de ses services ; liste des 100 rendez-vous les plus récents, sans adresse e-mail du client. Les créneaux et congés existants restent gérables.
- Administrateur : filtre local des comptes par e-mail ou rôle, en complément de l'activation/désactivation et du tableau de bord.
- Les mises à jour du prestataire rafraîchissent la liste publique dans la même page. Les droits backend limitent les opérations au compte connecté ; un prestataire ne voit pas les rendez-vous d'un autre. Les règles de conflit sur les services restent en vigueur.
- Les anciens clients API peuvent omettre catégorie et description : valeurs par défaut à la création, conservation à la modification.

## Tests et limites
- Tests MockMvc/PostgreSQL : validation, refus d'accès client, modification d'un autre prestataire refusée, visibilité publique, cloisonnement des rendez-vous.
- Playwright : inscription d'un prestataire fictif, édition de sa fiche, publication et recherche d'un service ; parcours de réservation et espaces des rôles existants.
- La liste des rendez-vous prestataire est limitée à 100 sans pagination ; la recherche administrateur filtre les comptes déjà chargés. Aucun e-mail réel ni paiement réel. Pas d'essai sur appareil physique ni audit de sécurité complet ; application non prête pour la production.
