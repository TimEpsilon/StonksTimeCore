# Guide de StonksTimeCore — StonksLand V3

> « Time is Money » : dans StonksLand, votre argent **est** votre temps de vie.

Ce guide décrit toutes les fonctionnalités du mod **StonksTimeCore** et ses interactions avec les autres mods du modpack **StonksLand V3**. Les valeurs indiquées sont celles par défaut ; elles se règlent dans `config/stonkstimecore-server.toml` (voir [configuration.md](configuration.md)).

## Sommaire

1. [Le temps, c'est de l'argent](#1-le-temps-cest-de-largent)
2. [Les points de vie liés au temps](#2-les-points-de-vie-liés-au-temps)
3. [Mort et faillite (bankrupt)](#3-mort-et-faillite-bankrupt)
4. [Le SCT : la valeur des objets](#4-le-sct--la-valeur-des-objets)
5. [Le Stonks Temporal Chronoscope](#5-le-stonks-temporal-chronoscope)
6. [Golden Ticket et Slot Machine](#6-golden-ticket-et-slot-machine)
7. [Les Stonks Random Events](#7-les-stonks-random-events)
8. [Le Time Gear](#8-le-time-gear)
9. [L'école de magie « Time » (Iron's Spells 'n Spellbooks)](#9-lécole-de-magie-time-irons-spells-n-spellbooks)
10. [Interactions avec les autres mods](#10-interactions-avec-les-autres-mods)
11. [Options côté joueur](#11-options-côté-joueur)
12. [Commandes administrateur](#12-commandes-administrateur)

---

## 1. Le temps, c'est de l'argent

- Chaque joueur possède un compte bancaire **Create Numismatics**. Son solde est affiché en haut de l'écran sous forme de **temps restant**.
- **Chaque seconde**, le compte est débité de l'équivalent d'une seconde (`timeToMoney`, 1 par défaut : 1 seconde = 1 unité).
- Un nouveau joueur commence avec **4 heures** (`baseTime`).
- Pour gagner du temps, il faut **vendre des objets** dans le [Stonks Temporal Chronoscope](#5-le-stonks-temporal-chronoscope), ou gagner aux [Stonks Random Events](#7-les-stonks-random-events).
- Le compte reste un compte Numismatics normal : les pièces, les virements et les terminaux bancaires de Numismatics fonctionnent avec ce même solde.

## 2. Les points de vie liés au temps

Votre santé maximale dépend du temps qu'il vous reste :

| Temps restant | Effet |
|---|---|
| Moins de **30 min** (`dangerTime`) | Vous perdez 1 PV max toutes les **3 min** en dessous du seuil (`dtForLose1HP`), jusqu'à **−10 PV** (`minHP`). |
| Entre 30 min et 6 h | Santé normale. |
| Plus de **6 h** (`safeTime`) | Vous gagnez 1 PV max par tranche de **2 h** au-dessus du seuil (`dtForGain1HP`), jusqu'à **+20 PV** (`maxHP`). |

Quand votre solde tombe à **0**, vous subissez des dégâts chaque seconde (« succombé au flux du temps »).

## 3. Mort et faillite (bankrupt)

- **À chaque mort**, vous perdez **10 %** de votre argent (`deathLoss`), en gardant toujours au moins 10 secondes. L'argent perdu s'échappe sous forme de pièces autour de vous.
- Si vous **mourez avec un solde à 0**, vous devenez **bankrupt** :
  - tout le serveur est prévenu (message et cloche) ;
  - votre minuteur s'arrête ;
  - votre santé maximale est réduite ;
  - vous ne pouvez plus utiliser le **Bank Terminal** ni le **Chronoscope** ;
  - votre écran passe en **noir et blanc** (désactivable, voir [Options](#11-options-côté-joueur)) et les autres joueurs vous voient **translucide**.
- Seul un administrateur peut lever le statut bankrupt (`/stc`).

## 4. Le SCT : la valeur des objets

Le **SCT** (*Stonks Currency Translator*) donne un prix à chaque objet.

- Les prix sont **propagés par les recettes** : un objet fabriqué vaut la somme de ses ingrédients (un bloc de fer vaut 9 lingots de fer). Chaque valeur SCT est configurable via datapack. Pour regénérer une table SCT voir (StonksGraph)[https://github.com/TimEpsilon/GraphStonksLand]
- Le prix de chaque objet est visible dans son infobulle.
- **Le prix baisse quand un objet est beaucoup vendu.** Chaque type d'objet a son propre prix, commun à tout le serveur :
  - les ventes des **72 dernières heures** (`SCTReductionTime`) sont prises en compte ;
  - plus un objet est vendu, plus son prix baisse ; il remonte à mesure que les anciennes ventes sortent de la fenêtre de 72 h ;
  - le prix ne descend jamais sous **10 %** de sa valeur de base (`SCTReductionLimitProportion`).
- Conseil : **variez ce que vous vendez** plutôt que de vendre toujours le même objet.

## 5. Le Stonks Temporal Chronoscope

Le bloc qui transforme vos objets en temps.

- **Fabrication** : *Mechanical Crafting* de Create, avec plaques et brass ingots, Precision Mechanism, Electron Tube, Mechanical Crafter, mithril, Divine Soulshard et Energized Core d'Iron's Spellbooks, un M-Coin et un **Time Gear**.
- **Fonctionnement** :
  1. Alimentez-le en rotation Create à **30 RPM minimum**, sans surcharge de stress.
  2. Ouvrez-le, placez vos objets dans la grille, puis validez.
  3. La valeur SCT des objets est versée sur votre compte, et les objets sont détruits.
- Les objets **renommés**, les **pièces Numismatics**, les **Golden Tickets** et certains conteneurs (sacs à dos, tonneaux) ne sont pas acceptés.
- Le contenu des conteneurs (shulkers, etc.) est vendu, et le conteneur vous est rendu avec ce qui n'a pas pu être vendu.
- L'attribut **SCT Factor** multiplie l'argent reçu (par exemple avec l'effet **Lucky SCT**).
- Chaque objet vendu a une petite chance de se transformer en **Golden Ticket**, d'autant plus grande que l'objet est cher.

## 6. Golden Ticket et Slot Machine

- **Golden Ticket** : obtenu en vendant au Chronoscope. Il ne peut pas être revendu. Utilisable comme focus de l'école de magie **Time**.
- **Slot Machine** : fabriquée avec des brass plates, un Electron Tube, un Precision Mechanism, un Flywheel et un **Time Gear**.
- Faites un clic droit sur la Slot Machine avec un Golden Ticket : les rouleaux tournent, puis lancent un [Stonks Random Event](#7-les-stonks-random-events) tiré au sort. Chaque combinaison de symboles (pièce, 0, 7, cerise) correspond à un événement.

## 7. Les Stonks Random Events

16 événements, **3 positifs** et **13 négatifs**. Plus le poids est élevé, plus l'événement est fréquent. Tout le serveur est prévenu quand un joueur déclenche un événement ; survolez le message pour voir sa description.

| Événement | Combinaison | Poids | Effet |
|---|---|---|---|
| **Win Item** | 7 7 7 | 20 | Donne un objet aléatoire (table de butin `stonkstimecore:sre/give_item`). |
| **Jackpot** | 🍒 🍒 🍒 | 12 | Gagne ~**1 h** (±10 min). Un joueur bankrupt récupère son ticket. |
| **Lucky SCT** | 🪙 🪙 🪙 | 5 | **+50 %** d'argent au Chronoscope pendant **15 min**. |
| **Slow Down** | 0 🪙 🍒 | 4 | Le temps du **serveur** ralentit (×0,25) pendant 1 min. |
| **Speed Up** | 0 🪙 7 | 4 | Le temps du **serveur** accélère (×4) pendant 1 min. |
| **Life Link** | 🪙 7 7 | 4 | Pendant **1 h**, si un joueur meurt, **tout le monde meurt**. Celui qui est mort en premier perd le double d'argent. |
| **Spawn Mob** | 7 🍒 🪙 | 4 | Fait apparaître un monstre dangereux à vos pieds (tag `stonkstimecore:random_mob`). |
| **Bankrupt** | 0 🍒 🍒 | 3 | Perd ~**30 min** (±5 min), en gardant au moins 10 min. Un joueur déjà bankrupt meurt. |
| **Teleportation** | 🪙 🪙 0 | 3 | Téléportation aléatoire jusqu'à 1000 blocs, souvent **devant un train Create en marche**. |
| **Hot Potato!** | 0 0 0 | 3 | Vous avez **10 min** pour frapper un autre joueur et lui passer la patate, sinon vous mourez. |
| **Timeless** | 0 7 7 | 3 | Pendant **10 min**, chaque coup reçu vous coûte de l'argent. |
| **Boost** | 🍒 0 🍒 | 2 | Vous êtes projeté dans les airs. |
| **Growth Spurt** | 7 🍒 🍒 | 2 | Vous grandissez pendant 2 min (Pehkui). |
| **Shrinkflation** | 🪙 🍒 🍒 | 2 | Vous rapetissez pendant 2 min (Pehkui). |
| **Mirror** | 0 0 7 | 2 | Votre écran est retourné pendant 3 min. |
| **Oops All 1s!** | 7 🪙 🪙 | 1 | Santé, faim et durabilité de tout votre équipement tombent à **1**. |

## 8. Le Time Gear

- Un fragment de temps concentré, ingrédient des machines temporelles.
- **Obtention** : environ **1 coffre de butin sur 5000** et augmente avec le niveau de luck du joueur (coffres de structures, archéologie, coffres ominous, spawners de trial chambers…). Le serveur annonce chaque découverte. Apparait au-dessus du coffre une fois ouvert.
- **Utilisé dans** : le Chronoscope, la Slot Machine, la **Time in a Bottle** (mod *Time in a Bottle*) et le **Traveler's Compass** (mod *Traveler's Compass*), dont les recettes sont modifiées par StonksTimeCore.

## 9. L'école de magie « Time » (Iron's Spells 'n Spellbooks)

StonksTimeCore ajoute une école de magie **Time** (couleur cyan), avec ses attributs *Time Power* et *Time Resistance*. Le **Golden Ticket** sert de focus de l'école.

| Sort | Rareté min. | Niveau max | Recharge | Effet |
|---|---|---|---|---|
| **Boost** | Commun | 5 | 5 min | Repousse violemment les créatures autour du lanceur. |
| **Mirror** | Peu commun | 1 | 3 min | Orbe : retourne l'écran des joueurs touchés. Annulable avec un seau de lait.|
| **Growth Spurt** | Rare | 3 | 5 min | Orbe : fait grandir les créatures touchées. Annulable avec un seau de lait.|
| **Shrinkflation** | Rare | 3 | 5 min | Orbe : fait rapetisser les créatures touchées. Annulable avec un seau de lait.|
| **Time Stealing** | Rare | 4 | 10 min | Vole du temps au joueur ciblé et le donne au lanceur. |
| **Slow Down** | Épique | 1 | 15 min | Lance l'événement *Slow Down*. |
| **Speed Up** | Épique | 1 | 15 min | Lance l'événement *Speed Up*. |
| **Timeless** | Épique | 3 | 1 h | Orbe : les joueurs touchés perdent de l'argent à chaque coup reçu. Annulable avec un seau de lait.|
| **Hot Potato** | Épique | 1 | 1 h | Vous donne la *Hot Potato* (voir l'événement). Annulable avec un seau de lait.|
| **LifeLink** | Épique | 1 | 1 h 30 | Lance un *Life Link* sur le serveur. |

- Les orbes (Mirror, Growth Spurt, Shrinkflation, Timeless) explosent dans un rayon de 3,5 blocs et touchent les créatures en vue.
- *Time Stealing*, *Slow Down*, *Speed Up*, *Hot Potato* et *LifeLink* n'ont d'effet que lancés **par un joueur**.

## 10. Interactions avec les autres mods

| Mod | Interaction |
|---|---|
| **Create** | Le Chronoscope est un composant cinétique (≥ 30 RPM). Les recettes utilisent des pièces Create. L'événement *Teleportation* cherche les trains en marche. |
| **Create Numismatics** | Le solde du compte bancaire **est** le temps du joueur. Bank Terminal bloqué en faillite. La pièce *Sun* entre dans la recette du Chronoscope. |
| **Iron's Spells 'n Spellbooks** | École **Time** et ses 10 sorts. Matériaux d'Iron's dans la recette du Chronoscope. |
| **Iron's Restrictions** (modpack) | Les sorts Time **ne peuvent pas** être appris via l'*Unfinished Manuscript*. Un *Time Manuscript* existe. |
| **Dark Doppelganger** (modpack) | Le boss utilise des sorts Time : **Boost** dès la phase 2, *Slow Down* / *Speed Up* en phase 3, puis **Mirror**, **Shrinkflation** et **Timeless** en phase finale. |
| **Pehkui** | Gère la taille des joueurs pour *Growth Spurt* et *Shrinkflation*. |
| **Jackpot** (modpack) | Les effets de StonksTimeCore sont exclus des potions aléatoires de Jackpot. |
| **Born in Chaos**, **Artifacts** | Leurs monstres (Krampus, Mother Spider, Mimic…) font partie de l'événement *Spawn Mob*. |
| **Randomium** | Génération du minerai ajustée par le mod. |
| **Time in a Bottle**, **Traveler's Compass** | Recettes modifiées pour demander un **Time Gear**. |
| **Curios**, **Sophisticated Backpacks** | Les sacs à dos ne sont pas acceptés par le Chronoscope. |
| **LambDynamicLights** (modpack) | Les orbes de sorts Time éclairent autour d'elles. |

## 11. Options côté joueur

Dans **Config -> StonksTimeCore** :

| Option | Défaut | Effet |
|---|---|---|
| **Noir et blanc (bankrupt)** (`applyShader`) | Activé | Affiche l'écran en noir et blanc quand vous êtes bankrupt. Le changement s'applique immédiatement. |
| `seeOutAsTranslucent` | Activé | Affiche les joueurs bankrupt en translucide. |

Fichier : `config/stonkstimecore-client.toml`.

## 12. Commandes administrateur

Toutes sous `/stc` (permission opérateur) :

- **Temps** (`/stc timer get|set|add|running`) : lire, définir ou ajouter du temps à un joueur ; mettre en pause ou relancer tous les minuteurs.
- **Bankrupt** (`/stc out get|set`) : lire ou changer le statut bankrupt d'un joueur.
- **Événements** (`/stc events list|add|remove`) : lister, lancer ou arrêter un Stonks Random Event pour un joueur.
- **Time Gear** (`/stc timegear <gear> <joueur>`) : change le propriétaire d'un Time Gear posé au sol.
- **Outils de génération** (`/stc equiv generate`, `/stc loots generate|match`) : exportent les objets et les recettes pour recalculer la table SCT, et analysent les tables de butin.
