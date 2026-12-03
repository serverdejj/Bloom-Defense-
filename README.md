# BloomDefense 0.7.0 — prototipo del motor y lobby
BASTION MC · Purpur 1.21.11 · Java 21

## Compilar
Sube el contenido de esta carpeta (incluida `.github`) a la raíz de un repositorio GitHub. Actions > Build BloomDefense > Run workflow. Descarga el artifact y extrae `BloomDefense-0.7.0.jar`. Alternativamente, con Maven y Java 21: `mvn clean package`. Copia el JAR de `target/` a `plugins/` y reinicia. No copies el ZIP de código a plugins.

No se ha podido compilar aquí: no hay Maven ni acceso al repositorio de Paper desde el entorno. No se ha probado en Purpur ni en Bedrock. Usa un servidor de pruebas vacío, no producción. La restauración del inventario es en memoria; una caída abrupta podría perder el inventario de prueba. No lleves objetos valiosos. Haz copia de seguridad.

## Primera prueba
1. Entra como OP, ejecuta `/bloom prueba facil`. Se genera un mundo vacío con arena 30x30, recorrido y maceta provisional.
2. Tienes $500 y tres unidades provisionales en hotbar. Clic derecho con una unidad sobre césped cerca del recorrido (hasta 5 bloques) para colocar. Clic derecho sobre el bloque bajo una unidad para consultar, mejorar o vender.
3. `/acceptar` adelanta preparación o la oleada una vez que todos los enemigos de esa oleada hayan aparecido. Los enemigos anteriores continúan vivos.
4. `/salir` abre confirmación. El inventario anterior se restaura al salir normalmente. Tras victoria/derrota, elige jugar de nuevo o lobby en 15 segundos. La arena se reutiliza.
5. `/bloom jugar solo facil` prueba cola; también duo/trio/squad. La cola es por comando, no plataforma física. `/bloom perfil` muestra victorias y Seed Coins. `/bloom rendimiento` muestra contadores y tiempo promedio del motor (no TPS/MSPT completos).
6. Prueba en Java y luego Bedrock a través de tu proxy. No requiere plugins externos en esta versión.

## Alcance real
Prototipo: mundo y arenas reutilizables, colas por comando, dificultad progresiva, preparación, oleadas procedurales, HP base, combate sencillo con tres unidades, mejoras/venta con confirmación, dinero individual, recompensas básicas persistentes YAML, votos, salida y revancha, métricas básicas. Las cifras son de prueba. No incluye aún plataformas físicas, PARTY, votación de mapas, schematics, GUI de administración, colección, invocaciones, SQLite, habilidades, animaciones, XP, enciclopedia, El Regador/El Ventas, stress test, campo de pruebas independiente ni paquetes de recursos. Los textos no son todavía 100% configurables: config.yml contiene los ajustes básicos. No hay garantía de rendimiento para 50 partidas. El mundo de prototipo es reservado al plugin; no usar como lobby.

## Informe de errores
Enviar latest.log, config.yml y versión exacta de Purpur; si falla la compilación, enviar el log de Actions. No usar /reload del servidor.

## 0.4.0
- Etiquetas actualizadas cada tick, interpolación de un tick; formato y altura en `player-tag` (reemplaza la antigua altura `visuals.player-label-height`).
- `/bloom prueba facil`: cinco oleadas y jefe final, sin progreso ni monedas permanentes.
- Compilación con ruta de artefactos independiente de versión.

## 0.5.0
Nametags montados directamente, desmontaje previo a viajes de jugadores. Configuración independiente `plugins/BloomDefense/nametags.yml`; `/bloom reload` recarga solamente nametags. Prueba primero entrada, salida, revancha y movimiento de enemigos. No requiere BastionMCNameTangs.

## 0.6.0
- Botones de chat para preparación y adelanto; `/accept` es alias de `/acceptar`. Los botones antiguos no votan en otra oleada o partida.
- Los votos repetidos no cuentan; el contador se anuncia al votar.
- Textos nuevos en config.yml (se agregan por defecto al iniciar); `/bloom reload` recarga configuración y nametags.
- Altura predeterminada de nametag del jugador: 0.2. Conserva los archivos existentes.

## 0.7.0 — Lobby
- /bloom setspawn, /spawn, /lobby.
- /bloom plataforma wand: selecciona dos esquinas del suelo con clic izquierdo y derecho.
- /bloom plataforma crear facil|normal|dificil; eliminar; lista.
- Menú de modalidad al pisar cada plataforma; colas independientes por dificultad y capacidad. /salir abandona la cola.
- lobby.yml guarda coordenadas; holograms.yml y lobby-menus.yml permiten personalización.
- Arena sin entidades externas; lobby sin mobs naturales, conservando decoración y NPC virtuales.
- Aún usa arena provisional; PARTY, mapas definitivos y votación de mapas pendientes.

## 0.8.0
Menú de modalidades de 45 slots, decoración y cabezas con skin del jugador por defecto; texture-url permite URL HTTPS de textures.minecraft.net por modalidad. Nametag montado del lobby configurable; colección y nivel aún no implementados, se muestran 0/200 y 1 como valores iniciales; Seed Coins se leen del saldo existente. Se migran los slots antiguos estándar y se conservan lobby.yml y configuraciones. No compilado localmente.

## 0.8.3
Persistencia de lobby con coordenadas explícitas, migración de Location, copia lobby.yml.bak y escritura temporal. /bloom plataforma lista muestra coordenadas. No sustituir lobby.yml.

## 0.10.0 experimental
El Ventas, cactus, hongo, flor_hielo y regador. Modelos vanilla provisionales. El Ventas usa un barril y frutas decorativas y un aldeano miniatura; camina por la arena plana, no hay navegación general de obstáculos ni animaciones 3D definitivas. El Regador usa partículas de agua. Perfil GUI y estadísticas desde esta versión. Las cajas siguen pendientes. Se convierten los girasoles de prueba de la colección en ventas, manteniendo cantidades y variantes. No se modifica lobby.yml ni nametags.yml. Sin compilación o prueba de servidor en este entorno.

## 0.10.1
Nametags visibles, escala .65 y rango 3.5; entrega de prueba cada 10s tras volver al puesto; interacción de aldeanos cancelada; agua animada e hielo adherido provisional. Colección real empieza vacía: usar /bloom planta give para pruebas. No sustituir YAML existentes. Compilar y probar en Purpur.

## 0.10.2
- Regador colocable en cualquier césped válido de la arena; camina hacia la base dañada, riega con partículas y cura gradualmente sin sonido, y vuelve a su posición. Intervalo de prueba de 10 s después de regresar. No muestra círculo de alcance. Movimiento directo provisional para mapas planos.
- Iconos de cabeza de aldeano para Ventas y Regador, configurables con icon-texture-url. Referencias: https://minecraft-heads.com/custom-heads/head/70578-villager-farmer y https://headdb.org/details/72addbc1-e43e-3b0f-82a8-d89255e3509a .
- La visibilidad del aldeano real depende también del cliente y del tracking del servidor; no se altera spigot.yml automáticamente. Si desaparece, probar distancia de entidades del cliente al 200% y revisar world-settings.bloom_prototype.entity-tracking-range en spigot.yml.
- Sin cambios en el sonido de Ventas ni en los datos guardados.

## Cajas físicas (0.11.0)
- `/bloom caja set comun|encantada|mistica|evento`: colocar en el lobby.
- `/bloom caja remove <tipo>`, `/bloom caja lista`, `/bloom caja reload` (OP).
- Ubicaciones guardadas inmediatamente en `crates-locations.yml`, con respaldo `.bak` al actualizar. Se restauran al cargar el chunk.
- `/bloom coins give|remove|set <jugador conectado> <cantidad>`, `/bloom coins balance <jugador conectado>` (OP o consola).
- Abrir 1 o 10; las recompensas se guardan antes de la animación. Si no hay caja física cerca, se muestra directamente el resumen.
- Las rarezas sin plantas disponibles se excluyen de las tiradas hasta que se agreguen unidades. Los porcentajes del resultado son por planta y por tirada.

## 0.12.0 — Venta y evolución

- `/venta` (`/vender`): clic izquierdo añade una unidad a la selección, derecho retira una, Shift añade/retira diez. El papel de la derecha muestra el desglose y total. El botón verde confirma; cerrar o cancelar descarta la selección.
- `/evolucion` (`/evolucionar`): selecciona una planta en la fila inferior y pulsa el espacio central; elige una evolución a la derecha. En el segundo menú agrega unidades con clics o con el botón de tolva. El resultado aparece a la derecha y ACEPTAR se habilita al completar la cantidad. Las selecciones son virtuales: no se depositan ítems reales ni se consumen unidades hasta confirmar.
- Cactus Evolucionado: 10 Cactus normales por ahora. No aparece en cajas. Estadísticas y precios provisionales, configurables en `config.yml` y `trading.yml`. Las últimas copias equipadas quedan reservadas; desequipar para vender/evolucionar todas.
- Colección: un icono por variante, contador visual hasta 99 y cantidad completa en nombre/lore para 100–200; equipamiento muestra una unidad. Se conserva la capacidad existente y los datos de jugadores.
- Actualización: detener servidor, respaldar `plugins/BloomDefense`, reemplazar únicamente el JAR compilado. `trading.yml` se crea automáticamente; la nueva planta se añade a la configuración sin reemplazar valores existentes.

### 0.13.0
- Cofre de cajas desactivado por defecto; migración única del hotbar y retirada de ítems marcados antiguos. `/cajas` sigue disponible.
- Evolución: selección directa en un clic, sin paso intermedio.
- Mascotas: clic derecho en `/plantas`, repetir para retirar. Una por jugador, guardada en players.yml, solo en lobby. Clic derecho en equipamiento conserva favoritos.
- `pets.yml`: movimiento WALKING/FLYING, escala, distancia, altura y velocidad por unidad. Las terrestres usan navegación de aldeano; las voladoras usan ItemDisplay. Apariencias provisionales; comprobar navegación y visibilidad en servidor Java/Bedrock.

## 0.14.0 — Seguidores, enemigos y Bloom Pass (pruebas)
- `/plantas` o `/unidades`: colección; clic derecho selecciona o retira el seguidor; estrella amarilla. El seguidor usa el desplazamiento real del jugador, no el giro de cámara. `pets.yml` controla tamaño, etiqueta, altura, velocidad y movimiento.
- Oleadas: normal desde 1, corredor desde 3, saboteador desde 5, jockey desde 10, mago sanador desde 15. Los enemigos anteriores siguen siendo elegibles; pesos, vida, velocidad, habilidades y multiplicador de cantidad por dificultad en `config.yml`. Para probar todos con `/bloom prueba`, establecer `test.waves: 20` (las pruebas no otorgan XP ni recompensas).
- `/pase` (`/battlepass`): 100 niveles, cinco niveles por página, dos pistas. XP por oleadas completadas y victorias en partidas reales; curva inicial 250 XP, +25 por nivel, total 148750 XP. La duración objetivo requiere medir partidas reales.
- `battlepass.yml`: cambiar `season` únicamente cuando se quiera publicar otra temporada; no hay reinicio por fecha. XP, premios, títulos y enlace configurables. Las recompensas premium provisionales son títulos cosméticos fijos: cada cinco niveles se entrega una caja física con un título anunciado, sin azar. Compra desactivada por defecto. La caja gratuita del nivel 100 usa 25% secreta y 75% común; no se consume mientras no existan ambos pools. Las otras cajas gratuitas usan las probabilidades de `crates.yml`.
- Reclamar una caja cierra el menú y entrega un ítem vinculado al jugador con token de un solo uso. Clic derecho en lobby para abrirlo, con una animación provisional de caja, bolsa y recompensa. Los títulos se equipan en el botón de títulos del pase. Los títulos obtenidos y cajas pendientes permanecen al cambiar de temporada.
- Admin OP/consola: `/bloompass setlevel <jugador> <nivel>`, `/bloompass xp add <jugador> <cantidad>`, `/bloompass premium give <jugador>`, `/bloompass premium remove <jugador>`, `/bloompass reload`. `/bloompass recover <jugador>` repone los tokens pendientes que no se encuentren en el inventario (usar solo si se perdieron; una copia anterior del mismo token no puede entregar una segunda recompensa).
- No borrar `players.yml` ni configuraciones existentes. Hacer copia de seguridad antes de instalar. Los valores nuevos tienen defaults; se conserva la configuración anterior salvo migraciones de nombres/escala predeterminados. Modelos, poses, apertura con tapa animada y cosméticos definitivos quedan para la fase de texturas.

### 0.15.0
- Seguidores con movimiento controlado por el plugin y nametag actualizado cada tick; altura y escala configurables. Los aldeanos ya no usan IA vanilla.
- Bloom Pass: siete niveles por página, premium arriba (morado), gratuito abajo (verde), flechas laterales y cabeza con progreso. Conserva la temporada y las recompensas.
- Hotbar de partida: nombre y precio real de colocación; estadísticas por función y nivel máximo sin precio de mejora. `config.yml` → `unit-menu`.
- Balance: velocidades y pesos de aparición ajustados, magos acompañados de saboteadores, multiplicadores por dificultad y animaciones de pociones visuales sin efectos vanilla.
- Las migraciones actualizan únicamente valores anteriores reconocidos y agregan defaults. Conserva `players.yml` y las configuraciones. Haz una copia de seguridad antes de actualizar.
- Pruebas pendientes: compilación Maven/Paper y validación dentro de Minecraft Java/Bedrock.

## 0.16.0
- Seguidores humanos con nametag montado.
- Pase: glow reclamable, Bloom Coins cosméticas sin uso, compra slot 8 y títulos slot 45.
- Hotbar con precio verde y lore; contadores de espera de apoyo y nametags bajos.
- Daño de base verificado por posición y entidad válida, registro en consola y tope configurable por enemigo.

## 0.17.0
- Perfil abrevia estadísticas; pase reclamado usa tinte gris con brillo.
- `/bloompass setlevel <jugador> <nivel>` y `/bloompass premium give <jugador>` (OP/consola).
- Nivel 100: caja secreta premium garantizada y gratuita al 25%. Configurar primero `pools.secreta` en crates.yml con unidades existentes; sin ellas la caja no se consume.
- Configuración de alturas individuales en `nametags.yml`, escalado de enemigos por jugador y cooldowns individuales en `config.yml`.
- La actualización migra los valores de balance y los mensajes predeterminados sin borrar players.yml ni los datos de mapas.

## 0.18.0
- Premium boxes now award units; previously unconsumed cosmetic tokens open unit boxes. Secret pool must be configured before secret boxes can open.
- Configurable audio, vote separator, five-second result delay, smaller plant labels, reduced targeting scans.
- OP creative lobby: `/bloom bloque` copies the targeted block state. Right-click a solid adjacent block to place a noncolliding persistent display; left-click its interaction entity to remove it. Doors are placed one half at a time. Test on Java and Bedrock before production.
- `/bloom rendimiento` reports plugin engine time and entity counts; no capacity guarantee without a multiplayer load test.

## 0.19.0
- Escala individual Ventas 0.36; contador gris de sabotaje para todas las unidades.
- Enemigos no jefes: factores por oleada de origen 6–10 1.2, 11–15 1.5, 16+ 2.0 (no acumulativos).
- Audio individual de habilidades exitosas, limitado por partida.

## 0.20.0
- Votaciones en varias líneas, confirmación individual y progreso para compañeros.
- Dinero abreviado en actionbar y nametags de partida; Seed Coins abreviadas en nametag de lobby.
- Escala de plantas 0.40; conserva ajustes personalizados diferentes.

## Battle Park 0.23.0 — Maestría y sacrificios

- `/maestria` (también `/evolucion`): progreso persistente por unidad/variante, desde cero, sin importar estadísticas históricas. Se cuentan daño efectivo, bajas, entregas, dinero generado y HP aportados; una victoria por tipo colocado en una partida ganada. No se cuentan partidas de prueba. Las evoluciones se reclaman manualmente una sola vez por destino y conservan el original. Se requiere espacio en la colección.
- `/sacrificar`: seleccionar rareza, combinar copias excedentes (izquierdo +1, derecho -1, shift ±10), confirmar y ver animación de 5 segundos por defecto. Una copia de cada variante queda protegida. El resultado y el consumo se guardan antes de la animación; cerrar la GUI no cancela la operación. El premio es aleatorio de la lista completa de la rareza destino en `crates.yml`, no de la rotación actual. Las opciones sin recompensas válidas se bloquean.
- `mastery.yml` se crea automáticamente; incluye requisitos, costes, probabilidades, destinos, elementos GUI y sonidos. Actualmente solo Cactus tiene evolución configurada; se pueden añadir otras cuando existan en `config.yml`. No borrar `players.yml` ni la carpeta del plugin. Los requisitos de Poco común utilizan el mismo valor que Común por defecto.
- Compilar mediante el workflow existente de GitHub Actions (Java 21). Probar ambos menús, reclamación, reinicio, partidas normales y de prueba, y sacrificios antes de producción.

### 0.23.7
- Nuevos modelos NPC externos: aplicar el parche de recursos Java sobre el paquete existente. Los IDs internos mage (Maestría) y witch (Sacrificio) se conservan.
- Orientación, escala y altura de hologramas configurables con las nuevas claves model-*; se mantienen coordenadas y datos anteriores.
- Caja del pase: orientación horizontal hacia el jugador con compensación configurable.
- Partículas de cola por dificultad, configurables y sin entidades persistentes.
- Requiere compilar con Maven/Java 21 y probar en Purpur. No borrar configuraciones existentes.
