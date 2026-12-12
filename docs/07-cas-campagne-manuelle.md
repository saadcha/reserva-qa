# Campagne manuelle — à exécuter

**Statut : non exécutée.** Les cas ci-dessous sont des instructions, pas des résultats. Renseigner la version, la date, l’environnement, l’observé, le statut et la référence de preuve après chaque exécution. Utiliser une base et des comptes fictifs. Ne pas joindre de secrets ou de cookies.

| ID | Priorité | Précondition et étapes | Résultat attendu | Observé / statut / preuve |
|---|---|---|---|---|
| MAN-CPT-01 | P1 | Créer un client avec une adresse fictive unique et un mot de passe valide ; se connecter. | Compte créé et rôle client connecté. | Non exécuté / — |
| MAN-CPT-02 | P1 | Tenter l’inscription avec une adresse déjà utilisée et un mot de passe trop court. | Rejet et message compréhensible, aucun doublon. | Non exécuté / — |
| MAN-CPT-03 | P1 | Demander un code en démo ; un admin de démo le lit dans la boîte fictive ; réinitialiser et se connecter avec le nouveau mot de passe. | Nouveau mot de passe accepté ; ancien code inutilisable ; aucun vrai mail. | Non exécuté / — |
| MAN-ADM-01 | P0 | Se connecter en client puis essayer l’URL API admin. | Accès refusé ; aucune liste utilisateurs divulguée. | Non exécuté / — |
| MAN-ADM-02 | P0 | Admin désactive puis réactive un compte sans réservation active future ; essayer une session existante puis connexion. | Session invalidée, connexion refusée pendant la désactivation, puis de nouveau autorisée. | Non exécuté / — |
| MAN-ADM-03 | P1 | Créer une réservation future active puis essayer de désactiver son client et son prestataire. | Désactivation refusée, réservation conservée. | Non exécuté / — |
| MAN-SRV-01 | P1 | Prestataire crée un service valide, le modifie puis l’archive sans réservation active. | Valeurs visibles, service archivé absent du catalogue client. | Non exécuté / — |
| MAN-SRV-02 | P1 | Réserver un service puis demander sa modification et son archivage. | Actions refusées tant que la réservation future est active. | Non exécuté / — |
| MAN-DISP-01 | P1 | Ajouter un congé sur un créneau libre puis chercher la date. | Aucun créneau chevauchant le congé n’est proposé. | Non exécuté / — |
| MAN-RES-01 | P0 | Avec deux clients, demander le même créneau simultanément. | Une seule réservation active ; l’autre demande est refusée. | Non exécuté / — |
| MAN-RES-02 | P1 | Réserver, payer fictivement, puis tenter de reporter vers un créneau occupé. | Report refusé ; réservation initiale conservée. | Non exécuté / — |
| MAN-RES-03 | P1 | Tenter l’annulation à plus puis moins de 24 h ; utiliser des données de test adaptées. | Acceptée à 24 h pile ou plus, refusée en dessous. | Non exécuté / — |
| MAN-EXP-01 | P1 | Laisser expirer une réservation en attente puis tenter le paiement. | Paiement refusé et créneau libéré. | Non exécuté / — |
| MAN-UI-01 | P2 | Parcourir les formulaires au clavier et sur écran mobile. | Contrôles accessibles, messages lisibles ; enregistrer les écarts. | Non exécuté / — |

## Fiche d’exécution à copier
- ID / version / date / navigateur :
- Préconditions et données fictives :
- Étapes réalisées :
- Attendu :
- Observé :
- Statut : Réussi / Échec / Bloqué / Non exécuté
- Preuve expurgée et lien vers l’anomalie éventuelle :
