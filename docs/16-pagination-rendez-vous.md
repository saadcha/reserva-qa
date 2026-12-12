# Pagination des rendez-vous prestataire

L'espace prestataire affiche 10 rendez-vous par page, ordonnés par date de rendez-vous décroissante puis identifiant décroissant. Les boutons suivant et précédent parcourent l'historique au-delà de 100 résultats ; actualiser revient à la première page.

L'API `/api/provider/bookings/page` utilise un curseur composé de `beforeStart` et `beforeId`, avec une limite par requête de 1 à 50. L'identité du prestataire provient de la session, jamais d'un identifiant fourni par le navigateur. La route précédente `/api/provider/bookings` reste disponible pour compatibilité. La migration V8 ajoute un index pour ce parcours.

La liste est dynamique et non un instantané figé : si un rendez-vous est créé ou reporté pendant la navigation, sa position peut changer ; actualiser pour repartir de la première page. L'interface n'affiche ni e-mail client ni nombre total. PostgreSQL/MockMvc vérifie 105 rendez-vous à date identique, absence de doublons et isolation des comptes ; Playwright vérifie les boutons avec des réponses API simulées.

Une sauvegarde locale a été réalisée avant V8 dans `/home/user/reserva-backups/reserva-dev-avant-v8.dump` (hors dépôt).
