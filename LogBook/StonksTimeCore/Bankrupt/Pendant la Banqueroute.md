
Tous les x temps, le joueur prend des malus aléatoires et stackables. Le jeu doit rester jouable mais profondément désagréable. Quelqu'un qui ferait une run challenge bankrupt only devrait être capable de continuer à jouer (pas de débuff incapacitant et permanents)
# Malus
## Permanent
- Pop Ups / ads (plusieurs fois)
- Désactivation elytra
- Impossibilité de clear un effet, il faut tanker ou régénérer (ou mourir)
- Impossible d'ouvrir sa banque ou de récupérer de l'argent au sol. Tout profit sert uniquement à rembourser sa dette. Un joueur qui garde son argent de coté ne peut donc pas l'utiliser ici, afin de le pénaliser de ne pas passer par le système officiel
## Events
- Spawn mob
- Teleport
- Boost
- Shrinkflation
- Growth Spurt
- Mirror
- Oops All Ones

## Effects
Les effets sont temporaires mais non retirables

- wither
- poison
- slowness
- mining fatigue
- darkness
- nausea
- hunger
- weakness
- levitation
- unluck
- infested
- bleeding (dégats CaC toutes les secondes)
- grievous (perte de protection par l'armure)
- stun (bloqué)
- tipsy (caméra bouge dans tous les sens)
- electrocuted (dégats électriques)
- antigravity (bloqué au même Y)
- slowed
- rend
- confusion (inversion commandes)
- **réduction reach**
- **plus de natural regeneration**
- **réduction conversion SCT**

Les 3 derniers ne sont pas encore implémentés, le reste est déjà existant sur le serveur
# La mort
Mourir n'augmente pas la dette. Ca serait injouable sinon.

# Le Debt Collector
Un personnage humanoïde qui apparait à l'horizon du joueur, dans une direction aléatoire, et qui avance lentement vers lui et uniquement lui. Aucun mob ne le target, personne d'autre que le joueur en question ne le voit. Si il est bloqué, ou si le joueur s'en éloigne trop, il disparait pour réapparaitre ailleurs à l'horizon. Si il touche le joueur, celui ci meurt et prend 2h de dette supplémentaire, le debt collector disparait. A mesure qu'il s'approche du joueur, des sons angoissants jouent. Quand il est à 10 blocs, un title rouge apparait en gros disant RUN. Un effet slowness fort est appliqué ainsi qu'un effet darkness. Un son angoissant se lance. Le debt collector n'est pas tuable, ne prend pas de dégâts et son seul but est d'atteindre le joueur banqueroute pour augmenter sa dette.
# La Loterie du Désespoir
Parfois, à la place d'une pub, le joueur a la possibilité de parier un malus contre du temps. C'est un all or nothing avec une roue. Soit la roue tombe sur un bonus et le joueur gagne +1h, soit elle tombe sur un malus et il s'applique pour 10x plus longtemps