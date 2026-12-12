# Boîte d'e-mails simulés

Chaque compte connecté possède une boîte persistante consultable : création, confirmation après paiement simulé, annulation, report et expiration. Chaque message est créé transactionnellement lors de l'enregistrement de la notification et peut être marqué lu. Il n'y a aucun envoi réel, serveur SMTP ni garantie de livraison : cette boîte est une simulation interne.

L'API utilise l'identité de session pour lire et marquer les messages ; elle ne permet pas de sélectionner un autre destinataire. L'écriture est protégée par CSRF et un identifiant appartenant à un autre compte répond 404. Les 100 messages les plus récents sont affichés ; il n'y a pas encore de pagination. La migration V9 a conservé les événements antérieurs en créant des messages explicitement signalés comme « ancien événement reconstitué ». Les nouveaux messages stockent leur contenu au moment de l'événement. Le texte ne contient pas d'horaire pour ne pas confondre un ancien créneau et son état actuel. Le code de récupération simulé existant reste séparé.

Tests : événements, cloisonnement client/prestataire, CSRF, lecture, non-régression du parcours de réservation. Aucun e-mail réel ; ne pas utiliser comme système de messagerie de production.
