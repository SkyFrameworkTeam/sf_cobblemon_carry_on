# sf_cobblemon_carry_on — "Cobblemon: Carry On"

Versiones objetivo: Carry On 2.2.6.13, Cobblemon 1.7.3 (Fabric = modpack CobbleTaka; NeoForge = mismas versiones de Modrinth).

## Qué fallaba
- `carryon-common.json` trae por defecto `cobblemon:*` en `forbiddenTiles` **y** en `forbiddenEntities`: hoy no se puede cargar nada de Cobblemon.
- Quitar eso de la config **no basta y es peligroso**: Carry On guarda la entidad como NBT, la borra, y al soltar crea
  una entidad **nueva** desde ese NBT. Con un Pokémon de tu equipo eso crea una copia desconectada del equipo
  (el original sigue en la party) → duplicado. Además dejaría cargar Pokémon ajenos o en combate.
- Bloques: PC y corral son de 2 bloques con propiedad propia (Carry On solo detecta `DoubleBlockHalf`) → se partirían;
  el corral además tiene Pokémon atados a su posición; la máquina de curación puede estar curando.

## Solución (código, mixins sobre Carry On)
- `PickupHandlerMixin`: antes de recoger un `PokemonEntity` o un bloque `cobblemon:*` aplica nuestras reglas; si pasan,
  lo aprueba para saltar SOLO la lista negra (`ListHandlerMixin`). El resto de comprobaciones de Carry On (distancia,
  tamaño máx., eventos de protección/claims, condiciones) siguen igual.
- Reglas de Pokémon: nunca en combate (ni el Pokémon ni el jugador), ocupado/evolucionando, en corral, montado/con jinete,
  de NPC o de otro jugador. Propio: solo si sigue en tu equipo. Salvaje: solo con `allowWildPokemon`.
- `CarryOnDataMixin`: al recogerlo marca el NBT con el UUID del Pokémon y del dueño.
- `PlacementHandlerMixin`: al soltar un Pokémon propio **no** se usa el NBT: se saca el Pokémon real del equipo
  (`Pokemon.sendOut`). Si ya no está en el equipo, ya está fuera, está debilitado o hay combate, no se crea nada.
  Al morir cargándolo se queda en su Poké Ball. No se permite apilarlo sobre otra entidad.
- Salvajes: camino normal de Carry On (el NBT es la única copia, no hay duplicado).

## Config `config/sf_cobblemon_carry_on.json`
`enabled`, `allowOwnPokemon` (true), `allowWildPokemon` (false), `allowUncatchableWildPokemon` (false),
`allowedBlocks` (por defecto `cobblemon:healing_machine`, `cobblemon:display_case`, `#cobblemon:gilded_chests`).
No hace falta tocar `carryon-common.json`. El tamaño máximo cargable sigue siendo el de Carry On
(`maxEntityWidth`/`maxEntityHeight`): Pokémon grandes no se pueden cargar salvo que lo subas allí.

## Pruebas
- NeoForge: auto-prueba en servidor dev real (jugadores falsos + Carry On + Cobblemon reales), 14/14 OK: ajeno bloqueado,
  propio se carga, al soltar 1 sola entidad y es el Pokémon real del equipo, sin duplicado aunque lo saques a mano
  mientras lo cargas, salvaje bloqueado, máquina de curación se carga y se suelta, PC bloqueado.
  (Código de la prueba retirado del mod.)
- Fabric: compila; las cadenas de los mixins salen remapeadas a intermediary en el jar (comprobado con javap).
  **No probado en ejecución**: Cobblemon no arranca en el entorno dev de Fabric con mappings Mojang (ver memoria de
  Healing Upgrade); hay que probarlo en un servidor de producción.
- **No probado**: el render en el cliente del Pokémon en brazos (lo dibuja Carry On creando la entidad desde el NBT en
  el cliente). Si se viera mal, sería un ajuste solo de cliente.

## Bug 2026-11-17: el Pokémon en brazos cambiaba de especie sin parar (arreglado en NF 1.0.4 / Fabric 1.0.5)
- Causa: Carry On dibuja lo que llevas creando la entidad desde el NBT en CADA fotograma
  (`CarryRenderHelper.getRenderEntity` -> `CarryOnData.getEntity` -> `EntityType.create(nbt)`). En el cliente,
  `PokemonEntity.load` decodifica "Pokemon" con `Pokemon.CLIENT_CODEC` (vía `sidedCodec()`), que no entiende el formato de
  guardado del servidor; falla y Cobblemon pone `createSidedPokemon()` = Pokémon nuevo de especie aleatoria. El NBT del
  servidor SÍ estaba completo; no había bucle de sincronización.
- Arreglo (solo cliente, mixin `CarryRenderHelperMixin` + `client/CarriedPokemonRender`): si lo que llevas es un
  Pokémon, se construye con el códec de servidor (`Pokemon.loadFromNBT`), se copian a la entidad los aspectos (shiny,
  forma regional, género) y la escala, y se guarda en caché mientras dure la carga. Un script de Carry On con render
  propio manda sobre esto. No toca datos guardados ni el servidor.
- Prueba (NeoForge, cliente real, `SFTEST_MODE=carry` en `_neoforge_clienttest`, clase CarryTest): Charmander, Eevee
  shiny y Vulpix de Alola. Antes: 47-49 especies distintas en 50 ticks. Después: 1 sola variante cada uno con sus aspectos
  (capturas: shiny plateado, Alola blanco). Al soltar: misma instancia del equipo, 1 sola entidad con ese UUID.
- Fabric: compila y el jar lleva el mixin remapeado a intermediary (coincide con Carry On Fabric); NO probado en un
  cliente Fabric real.

## Pose de abrazo 2026-12-04 (NF 1.1.0 / Fabric 1.0.7)
- Petición: llevar al Pokémon abrazado contra el pecho (como Misty con Togepi). Código en `client/HugPose` (común).
- Brazos 3ª persona/otros jugadores: `PlayerModelMixin` en **RETURN** de `PlayerModel.setupAnim` (ojo: en INVOKE-AFTER
  del super NO servía, algo posterior volvía a poner los brazos rectos de Carry On x=-1.3); después se copian a mangas.
  Valores: xRot -0.95, yRot ∓0.72, zRot ∓0.05.
- Pokémon 3ª persona: `CarryRenderHelperMixin` cancela `applyEntityTransformations` y recoloca (base 0.92, techo 1.4,
  delante del pecho). Escala = min(hugMaxScale, 0.5/alto (0.42 con Pokémon de hombro), 0.55/ancho).
- 1ª persona: `CarriedObjectRenderMixin` cancela `drawFirstPersonEntity`; dibuja los dos brazos (transformación
  vanilla de `renderPlayerArm` desplazada) y el Pokémon abajo en el centro.
- Inactivo (pose original de Carry On) si nada, planea con élitros, duerme, lleva algo que no es Pokémon o hay script.
- Config nueva: hugPose, hugOffsetX/Y/Z, hugMaxScale, hugWalkSway, hugBreathing. `load()` reescribe el archivo completo
  conservando valores (migración comprobada en servidor Fabric de producción con config antigua).
- Pruebas: NeoForge cliente real (`SFTEST_MODE=carry`, Togepi/Charmander/Eevee shiny/Vulpix Alola/Snorlax): capturas de
  1ª persona, frente y espalda bien; cada Pokémon 1 sola variante (bug de especie no vuelve); al soltar misma instancia y
  1 entidad. Fabric: servidor de producción arranca con 1.0.7 y migra la config; el render en cliente Fabric NO probado
  (no hay arnés de cliente Fabric), los mixins salen remapeados a intermediary (javap).
- No probado: solapamiento con Pokémon de hombro (solo lógica), otros jugadores vistos desde otro cliente (mismo código
  de PlayerModel, debería verse igual).
