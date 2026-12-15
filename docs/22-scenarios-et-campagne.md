# Scénarios isolés et campagne manuelle

Le profil `demo` peut initialiser un jeu de scénarios isolé avec `RESERVA_DEMO_SCENARIOS=true`. Il crée deux comptes dédiés, `scenarios-client@example.test` et `scenarios-prestataire@example.test`, tous deux avec `DemoScenario123!`, trois services fictifs et cinq réservations : confirmée, en attente, annulée, expirée et terminée. Ces comptes et rendez-vous ne sont pas les comptes de démonstration préexistants. Un marqueur transactionnel empêche toute duplication ; si l'une des deux adresses existe déjà, le jeu entier est ignoré sans modification de ce compte. Les rendez-vous actifs utilisent uniquement le prestataire créé pour ces scénarios.

La demande en attente expire normalement au bout de 15 minutes ; le jeu n'est pas recréé ensuite. Les dates sont construites au premier lancement : au fil du temps, les rendez-vous futurs deviennent passés. Ne pas activer ce jeu hors environnement fictif.

## Proposition de campagne manuelle

L’utilisateur a depuis signalé des essais partiels sur ordinateur Windows avec Edge. Les résultats communiqués et leurs limites figurent dans le [rapport QA](08-rapport-campagne-et-anomalies.md) ; la liste suivante est un plan, pas une preuve que chaque étape a été exécutée.

1. Sur ordinateur : ouvrir le catalogue, rechercher un service, accéder à sa fiche, se connecter et réserver un créneau. Vérifier l'état en attente, payer fictivement et voir la confirmation.
2. Reporter puis annuler un rendez-vous autorisé ; vérifier les notifications et la boîte d'e-mails simulés, puis tester un délai interdit.
3. Se connecter au prestataire : modifier la fiche, consulter les rendez-vous et vérifier les filtres ; tenter un congé sur une réservation active et vérifier le refus.
4. Se connecter à l'administrateur : filtrer comptes, prestataires, services et réservations ; vérifier qu'un client ne peut accéder aux routes d'administration.
5. Essais envisagés sur téléphone et tablette réels en portrait et paysage : navigation, clavier, affichage, formulaires et messages. Non exécutés : l’utilisateur ne souhaite pas les effectuer.

L’utilisateur a testé sur son ordinateur ; aucun téléphone ni tablette physique n’a été testé. Les tests automatisés en émulation mobile ne remplacent pas ces essais.

## Résultats automatisés

Les suites PostgreSQL vérifient l'idempotence des scénarios, les droits de la boîte, la protection CSRF et la création transactionnelle des messages (annulation en cas de rollback). Les parcours navigateur vérifient notamment la confirmation et la lecture d'un message. Voir les résultats CI du dépôt pour chaque exécution ; la liste ci-dessus est un plan, et non une preuve d’exécution.
