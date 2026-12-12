# Parcours client et activité prestataire

- Le choix du service précède maintenant la recherche de date et de créneaux. Changer de service ou de date efface le créneau précédemment choisi pour éviter de réserver par erreur.
- Après création, un récapitulatif présente le numéro, le service, l'heure, le prix figé et l'échéance ; il est clairement marqué en attente, pas confirmé. La confirmation n'intervient qu'après paiement simulé. Les notifications et la boîte simulée se rafraîchissent après les actions réussies du client.
- Le prestataire peut filtrer ses rendez-vous par statut côté serveur ; changer de filtre revient à la première page. La restriction aux rendez-vous de son propre compte est inchangée.
- Les vues d'administration et la boîte fictive ajoutées précédemment restent disponibles. Aucun envoi réel. Les messages fictifs sont conservés dans une boîte interne, sans envoi ni journal de livraison ; les événements antérieurs sont signalés comme reconstitués.

Tests : filtres et limites API, protection des rôles et pagination, parcours de réservation et récapitulatif, navigation du prestataire. Les tests manuels sur appareils réels restent à mener. L'interface reste une page structurée en sections ; les espaces ne disposent pas encore de routes indépendantes.
