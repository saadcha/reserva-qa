# Navigation entre catalogue et espace personnel

L'application présente désormais trois adresses : `/` (accueil et ancien parcours complet conservé), `/catalogue` (recherche et fiches publiques) et `/espace` (connexion puis espace associé au rôle). Les adresses peuvent être ouvertes directement et rechargées avec le serveur Vite de développement. Les espaces client/prestataire/administrateur partagent l'adresse `/espace` : les droits restent définis par la session et les contrôles backend, pas par l'URL. Une navigation mobile relie ces pages.

Depuis le catalogue, le choix d'un service ouvre `/espace?service=<id>` ; il survit au rechargement et à la connexion. Si le service n'est plus disponible, aucun autre n'est sélectionné automatiquement : le client est averti et doit choisir à nouveau. L'API reste l'autorité sur les disponibilités et les réservations.

La page d'accueil conserve l'ancien parcours pour compatibilité. Une adresse inconnue affiche une page introuvable côté interface ; en développement, le serveur SPA répond avec son document HTML, ce n'est donc pas une garantie de statut HTTP 404. Un déploiement statique doit configurer le repli vers `index.html` pour ces routes. Tests : navigation directe, rechargement, sélection transmise à la connexion, service absent et navigation mobile. Aucun appareil réel testé.
