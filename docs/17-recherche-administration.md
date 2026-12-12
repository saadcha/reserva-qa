# Recherche et pagination des comptes administrateur

L'espace administrateur recherche côté serveur par sous-chaîne d'e-mail ou de rôle, sans distinction de casse. Il affiche 20 comptes à la fois dans l'ordre des identifiants, avec navigation suivant/précédent. Toute nouvelle recherche repart de la première page. Une recherche vide affiche tous les rôles. Les caractères `%` et `_` sont traités littéralement.

La route `GET /api/admin/users/page?q=...&limit=20&afterId=...` est réservée aux administrateurs ; la taille est limitée à 50 et le filtre à 254 caractères. La route précédente `/api/admin/users` est conservée pour compatibilité ; elle n'est plus utilisée par l'interface et reste non paginée. Les actions d'activation et désactivation conservent les contrôles existants. Pas de pagination numérique ou de total ; les nouvelles inscriptions peuvent apparaître à la fin. La recherche de sous-chaîne peut nécessiter un parcours en base : pas de garantie de performance sur une base volumineuse.

Tests : 45 comptes fictifs sur plusieurs pages, recherche et casse, rôles, limites et autorisation client/prestataire ; navigation UI avec réponses API simulées. Les e-mails des comptes sont visibles uniquement aux administrateurs autorisés. Paiements, notifications externes et e-mails restent simulés.
