# Catalogue public — première étape vers une plateforme complète

## Parcours et règles
- Liste publique paginée, recherche par texte, ville et catégorie ; fiches service et prestataire.
- Seuls les services actifs de prestataires activés sont exposés. Les réponses publiques ne contiennent pas d'adresse e-mail.
- Le choix d'un service transmet sa sélection au formulaire de réservation, y compris après connexion client.
- Les profils, descriptions, catégories et comptes supplémentaires fournis en mode `demo` sont fictifs. Aucun paiement ni e-mail réel n'est effectué.
- Migration V7 : profil public créé pour chaque prestataire, profil par défaut pour les anciens comptes. Les prestataires peuvent modifier leur fiche publique, les catégories et descriptions de leurs services ; les anciens profils restent initialisés avec des valeurs par défaut. Les fiches sans service actif ne sont pas exposées.
- Si un e-mail des deux nouveaux comptes fictifs existe déjà, le remplissage supplémentaire est ignoré pour ne pas modifier un compte préexistant.

## Vérifications
- Test PostgreSQL/MockMvc : filtres, informations exposées, pagination invalide, service archivé et prestataire désactivé.
- Playwright Chromium : recherche, fiche service, fiche prestataire, sélection conservée après connexion et absence de résultat.
- Sauvegarde locale avant migration : `/home/user/reserva-backups/reserva-dev-avant-v7.dump` (hors dépôt).

Cette étape ne constitue pas une mise en production : les données restent fictives, les parcours de gestion et l'interface sont à enrichir, et aucun test sur appareil réel n'a été réalisé.
