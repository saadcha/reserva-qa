# Boîte d'e-mails simulés

Chaque compte connecté peut consulter ses 100 événements récents de réservation sous forme de messages fictifs : création, confirmation après paiement simulé, annulation, report et expiration. Aucun e-mail ni SMS réel n'est envoyé. Le contenu indique explicitement qu'il est simulé et renvoie à l'état actuel de la réservation.

Les messages ne sont pas des e-mails stockés ni un historique de livraisons : ils sont reconstitués à partir des notifications internes déjà enregistrées transactionnellement. Les événements anciens apparaissent donc aussi rétrospectivement. Le texte ne contient pas d'horaire historique, pour éviter de le confondre avec une date modifiée depuis. L'inbox est personnelle : l'API utilise l'identité de la session, sans paramètre de destinataire. L'administrateur ne peut pas lire la boîte d'un autre compte via cette route. Le code de récupération simulé existant reste séparé.

Tests PostgreSQL : création, confirmation, report et annulation, destinataires client/prestataire, cloisonnement et accès anonyme refusé. Parcours navigateur : lecture d'une confirmation fictive. Limites : 100 messages sans pagination, pas d'état lu distinct ni de livraison externe. Ne pas utiliser comme système de messagerie de production.
