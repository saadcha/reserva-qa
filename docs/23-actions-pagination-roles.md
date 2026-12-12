# Actions d'administration, pagination et adresses par rôle

- Un administrateur peut archiver ou réactiver un service et annuler une réservation. Confirmation demandée dans l'interface ; seules les requêtes autorisées et protégées par CSRF sont acceptées.
- Les actions réutilisent les règles existantes : refus d'archivage si une réservation active future dépend du service ; annulation seulement pour les statuts admissibles et au moins 24 heures avant ; un prestataire désactivé doit être réactivé avant une action sur son service. Aucun droit de report, suppression définitive ou paiement par l'administrateur n'a été ajouté.
- La migration V10 journalise les actions réussies avec l'acteur, l'action, la cible et la date, dans la même transaction ; pas encore d'interface de consultation du journal. Une annulation produit les mêmes notifications et messages simulés que l'annulation client.
- La boîte fictive affiche 20 messages par page par curseur et conserve la séparation des destinataires. L'ancienne API de liste limitée est maintenue pour compatibilité.
- Après connexion, l'adresse reflète le rôle (`/espace/client`, `/espace/prestataire` ou `/espace/administration`) et s'ajuste si l'utilisateur ouvre une adresse d'un autre rôle. Ce sont les contrôles côté serveur qui protègent les données ; l'adresse seule n'accorde aucun droit. Le serveur de déploiement doit servir le document de l'application sur ces chemins.

Tests : refus CSRF/rôles, conflit de réservation active, délai de 24 h, journal et notifications, pagination de plus de 20 messages et isolation, parcours navigateur et adresses de chaque rôle. Aucun appareil physique testé. Sauvegarde locale préalable à V10 : `/home/user/reserva-backups/reserva-dev-avant-v10.dump`.
