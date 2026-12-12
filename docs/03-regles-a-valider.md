# Règles et décisions à valider

Ces sujets sont ouverts : ne pas les traiter comme des choix validés sans accord explicite.

1. **Fuseau horaire** : quel fuseau de référence pour les réservations ? Proposition : `Africa/Casablanca`, stocker les instants en UTC et afficher l’heure locale.
2. **Limite d’annulation** : la fiche interdit à moins de 24 h. Proposition : autoriser exactement à 24 h, refuser strictement en dessous.
3. **Expiration** : la fiche prévoit 15 minutes sans paiement. Proposition : expirer dès que l’heure limite est atteinte ; définir ce qui arrive si paiement et expiration se produisent simultanément.
4. **Chevauchement** : proposition : intervalles [début, fin), même prestataire, statuts bloquants à confirmer. Deux réservations consécutives pourraient donc se toucher sans se chevaucher.
5. **Report** : proposition : mêmes contrôles de droits et de disponibilité qu’une nouvelle réservation ; délai de 24 h à confirmer.
6. **Notifications** : proposition : mode fictif enregistré côté application, aucun envoi réel au début.
7. **Authentification** : choisir entre session et jetons ; documenter expiration, déconnexion et réinitialisation. Les deux approches nécessitent une analyse de sécurité.
8. **Validation du prestataire** : clarifier le lien entre confirmation du prestataire, paiement simulé et statut confirmé.
9. **Données personnelles** : exclusivement fictives ; définir conservation, suppression et mentions adaptées au périmètre pédagogique.
