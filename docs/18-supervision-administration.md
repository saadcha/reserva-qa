# Supervision administrative

L'administrateur dispose de vues de consultation paginées des prestataires, services et réservations, accessibles uniquement au rôle ADMIN. Les recherches sont effectuées côté serveur et les filtres permettent de distinguer comptes actifs/désactivés, services actifs/archivés et statuts de réservation. Les réservations affichent l'e-mail client uniquement dans cet espace protégé. Pages de 20 éléments, curseur par identifiant ; pas de nombre total ni d'accès direct à une page donnée.

Les administrateurs peuvent archiver/réactiver les services et annuler les réservations ; les mêmes règles métier que pour les utilisateurs restent applicables. L’activation et la désactivation d’un compte restent dans la liste des utilisateurs. Un service actif d'un prestataire désactivé peut apparaître actif ici mais reste absent du catalogue public ; le statut affiché est celui du service, pas celui du compte. Une ancienne réservation sans instantané de nom est signalée comme historique. Les listes sont dynamiques, non figées pendant la navigation.

Tests : accès interdit aux visiteurs et aux rôles non administrateurs, recherches, statuts invalides et bornes, consultation navigateur des trois sections. Les actions administrateur réussies sont journalisées ; aucun paiement réel ni e-mail réel.
