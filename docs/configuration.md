# Configuration serveur — StonksTimeCore3

Fichier généré au premier démarrage du serveur :

```
config/stonkstimecore-server.toml
```

NeoForge recharge ce fichier au redémarrage du serveur. Les sections `timer` et `SRE` couvrent le gameplay ; la section **`database`** contrôle la base analytique **SQLite embarquée** et le cron de sauvegarde des soldes.

## Base de données embarquée (SQLite)

Les statistiques sont écrites dans un **fichier SQLite unique**, créé automatiquement dans la sauvegarde du monde :

```
<monde>/stonkstimecore/stonkstime.db
```

Aucun serveur de base de données à installer : le mod fonctionne **à l'identique en solo et sur un serveur dédié**. Sur un serveur, Grafana peut lire ce même fichier (voir [`grafana/`](../grafana/README.md)). Le fichier contient deux tables : `banks` (snapshots des soldes) et `sct_transaction` (transactions du chronoscope).

## Section `database`

| Clé | Type | Défaut | Description |
|-----|------|--------|-------------|
| `enableSqlStats` | bool | `true` | Active les écritures analytiques SQLite (snapshots banque + transactions SCT). Activé par défaut : la base étant embarquée (aucun serveur à installer), les stats fonctionnent en solo comme sur serveur. Passer à `false` pour tout désactiver (aucune écriture, aucun cron, aucune requête de stats). |
| `bankSaveIntervalSeconds` | int | `1` | Intervalle cron (secondes réelles) entre chaque snapshot des soldes bancaires vers la table `banks`. Minimum `1`. Utilise un thread dédié, indépendant des ticks serveur. |
| `grafanaSnapshotIntervalSeconds` | int | `15` | Intervalle (secondes réelles) d'export d'une **copie non-WAL** `stonkstime-export.db` que Grafana peut lire. La base live est en WAL, dont la mémoire partagée ne peut pas être `mmap` via un bind mount Docker — Grafana doit donc lire cette copie. Mettre `0` pour désactiver (ex. si Grafana lit le fichier live en natif). |

### Exemple — stats activées (défaut)

```toml
[database]
    enableSqlStats = true
    bankSaveIntervalSeconds = 60
    grafanaSnapshotIntervalSeconds = 15
```

Les données sont écrites dans `<monde>/stonkstimecore/stonkstime.db`, et une copie `stonkstime-export.db` est exportée pour Grafana. En solo, c'est suffisant. Sur un serveur, pointer Grafana vers la copie — voir [`grafana/`](../grafana/README.md).

### Exemple — désactiver les stats

```toml
[database]
    enableSqlStats = false
```

Le mod ne crée ni n'écrit aucun fichier de stats.

## Comportement selon `enableSqlStats`

| Composant | `false` | `true` (défaut) |
|-----------|---------|-----------------|
| Ouverture du fichier SQLite au démarrage | Ignorée | Établie (`banks`, `sct_transaction`) |
| `BankSaveScheduler` (cron soldes) | Non démarré | Planifié selon `bankSaveIntervalSeconds` |
| `GrafanaSnapshotScheduler` (copie Grafana) | Non démarré | Planifié selon `grafanaSnapshotIntervalSeconds` (si > 0) |
| Écritures SCT (chronoscope) | Ignorées | Upsert dans `sct_transaction` |
| Sauvegarde soldes (déconnexion / arrêt) | Ignorée | Upsert dans `banks` |
| `DatabaseRetryHandler` | Inactif | Réessaie les écritures en attente |

Les données de gameplay (temps, monnaie Create Numismatics, état « out ») ne passent pas par cette base et ne sont pas affectées par ce réglage.

## Banqueroute : pubs et Collecteur de Dettes

Dans `serverconfig/stonkstimecore-server.toml`, avec les autres réglages de la dette (`debtInterest`, `graceDuration`…) :

| Clé | Type | Défaut | Description |
|-----|------|--------|-------------|
| `bankruptcyAdInterval` | int | `180` | Secondes entre deux fausses pubs pour un joueur bankrupt. La première arrive 20 s après la faillite (ou la connexion). `0` coupe les pubs. |
| `debtCollectorEnabled` | bool | `true` | Active le Collecteur de Dettes (chasses en banqueroute et chasses nocturnes). |
| `debtCollectorCooldown` | int | `1200` | Délai moyen (s) avant que le Collecteur vienne pour un joueur bankrupt, après la faillite ou sa dernière capture (tiré entre 50 % et 150 %). |
| `debtCollectorPenalty` | int | `7200` | Secondes ajoutées à la dette d'un joueur bankrupt attrapé, ou retirées du compte d'un joueur non bankrupt attrapé. |
| `debtCollectorNightChance` | double | `0.2` | Chance, chaque nuit, qu'un joueur non bankrupt pris au hasard soit chassé. `0` coupe les chasses nocturnes. |
| `debtCollectorNightDuration` | int | `600` | Durée (s) d'une chasse nocturne avant que le Collecteur abandonne. |
| `debtCollectorSpeed` | double | `0.2` | Vitesse du Collecteur (0.1 = joueur qui marche, 0.23 = zombie). +30 % à moins de 10 blocs. |

## English summary

| Key | Default | Purpose |
|-----|---------|---------|
| `enableSqlStats` | `true` | Master switch for all SQLite analytics writes (embedded DB, enabled by default) |
| `bankSaveIntervalSeconds` | `1` | Wall-clock cron interval for bank balance snapshots |
| `grafanaSnapshotIntervalSeconds` | `15` | Interval for exporting the non-WAL `stonkstime-export.db` copy Grafana reads (`0` disables) |
| `bankruptcyAdInterval` | `180` | Seconds between two fake ads for a bankrupt player (`0` disables) |
| `debtCollectorEnabled` | `true` | Turns the Debt Collector on or off |
| `debtCollectorCooldown` | `1200` | Average seconds before the Debt Collector comes for a bankrupt player |
| `debtCollectorPenalty` | `7200` | Seconds of debt added (or of time taken) when caught |
| `debtCollectorNightChance` | `0.2` | Chance per night of hunting a player that is not bankrupt |
| `debtCollectorNightDuration` | `600` | Seconds before a night hunt gives up |
| `debtCollectorSpeed` | `0.2` | Movement speed of the Debt Collector |

The analytics database is an embedded SQLite file (`<world>/stonkstimecore/stonkstime.db`) — no external database server is required, and it behaves identically in singleplayer and on a dedicated server.
