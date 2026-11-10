# ShareWise – corrections apportées

Cette archive contient le projet complet corrigé, sans `node_modules`, `.next`, `target` ni métadonnées `.git`.

## Corrections

- Restauration des fichiers frontend suivis par Git qui avaient été supprimés : routes BFF, page de détail d'un groupe, composant Avatar et favicon.
- Rattachement des variables de thème au conteneur global `sw-shell`, afin que les pages Groups et Balances partagent les mêmes couleurs et styles.
- Chargement automatique des soldes et transferts lorsqu'un groupe est sélectionné dans le tableau de bord.
- Affichage des noms des membres dans les soldes et transferts lorsque le groupe est connu, au lieu d'afficher uniquement leurs identifiants.
- Ajout de `GroupMemberBalanceCheckerAdapter` : le module Groups interroge désormais le module Balances avant d'autoriser la suppression d'un membre.

## Démarrage

### Backend (terminal 1)

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### Frontend (terminal 2)

```powershell
cd frontend
npm install
npm run dev
```

Ouvrir `http://localhost:3000`.

## Vérification effectuée

- Vérification TypeScript frontend : `tsc --noEmit` réussie.
- La compilation Next.js complète et les tests Maven n'ont pas pu être exécutés dans l'environnement de correction, car le téléchargement de dépendances externes était inaccessible. Il faudra les lancer localement après installation des dépendances.

## Important

Cette archive ne contient pas le dossier `.git` : copie les fichiers corrigés dans ton dépôt local existant plutôt que de remplacer ton dépôt Git. Le dossier `node_modules` est volontairement exclu ; `npm install` le recréera.
