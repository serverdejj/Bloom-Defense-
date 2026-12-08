# Battle Park Defense 0.30.0 — Elyon exclusiva

Compatible en código con el proyecto Purpur/Paper 1.21.11 (Java 21). Resource Pack Java v49 requerido para los modelos. No se compiló ni ejecutó el servidor en el entorno de creación.

## Instalación
- Subir el código fuente a GitHub, incluyendo `.github/workflows/build.yml`, y compilar con Actions.
- Detener el servidor, hacer una copia de `plugins/BloomDefense/` y reemplazar el JAR. Mantener todos los YAML actuales: el plugin incorpora los defaults nuevos. `exclusive.yml` se genera al iniciar.
- Instalar el Resource Pack Java v49 completo. Conserva los recursos existentes de v48.

## Venta limitada (OP)
En el lobby, situarse en el bloque donde deben aparecer las raíces del modelo. Mirar hacia la dirección que tendrá la exhibición. Usar `/bloom exclusiva set elyon <precioSC> <stockTotal>`. Ejemplo: `/bloom exclusiva set elyon 2500 300`. No se elimina el cartel físico: puedes quitarlo manualmente.

- `/bloom exclusiva precio elyon 2500` cambia precio, sin reiniciar ventas.
- `/bloom exclusiva stock elyon 300` cambia el total de la edición, no las unidades restantes. No puede ser menor que las ya vendidas.
- `/bloom exclusiva limite elyon 1` limita compras por UUID (0 = sin límite individual).
- `/bloom exclusiva mover elyon` mueve/reactiva la exhibición sin modificar stock.
- `/bloom exclusiva quitar elyon` oculta la exhibición sin borrar las ventas.
- `/bloom exclusiva info elyon` muestra estado.
- `/bloom reload` relee exclusive.yml y config.yml.

El stock no se repone al vender, mover, recargar o reiniciar. Compras, saldos y stock se guardan juntos mediante el guardado atómico existente de `players.yml`. El stock es global para ESTA instancia; no hay sincronización multi-servidor. Las compras se validan al confirmar, no solo al abrir el menú. El límite inicial propuesto es una compra por jugador, configurable. El precio de compra es en Seed Coins, el de colocación en dinero de partida. Las unidades no salen de las cajas o sacrificios. Los comandos OP `/bloom planta give <jugador> elyon_evolucionado 1` y `/bloom planta give <jugador> elyon_shiny 1` sirven para pruebas o entrega administrativa; no consumen stock de la tienda. No se definió desbloqueo automático de evolución o Shiny. Las tres formas son distintas entradas de colección, con el mismo límite de colocación compartido. Los tres modelos Java son aproximaciones voxel construidas a partir de las referencias.

## Valores de combate provisionales
Los máximos solicitados son 100 (drenaje) y 400 (lanzallamas) de daño base, sin multiplicadores de combate. Los tres IDs tienen los mismos defaults: costo de partida 600, límite compartido 1, alcance 8 bloques, intervalos 40 ticks (2 s), drenaje 25/40/60/80/100 y lanzallamas 100/175/250/325/400. Drenaje aplica +20% daño recibido por 5 s sin acumulación. Lanzallamas daña enemigos frente a la unidad dentro del alcance, con semiancho 1.4 bloques. La barra Aura se carga por 2500 de daño efectivo y potencia temporalmente el daño de otras torres de ataque (no de las unidades económicas/curativas) cercanas +20% durante 10 s. No se acumula el multiplicador; se renueva cuando corresponde. Todos estos parámetros nuevos se pueden cambiar por YAML; los valores no confirmados se eligieron como punto de partida.

## Comprobación
Analizador sintáctico del JDK 21: aprobado. JSON, YAML, rutas nuevas, límites de coordenadas y estadísticas idénticas de las tres variantes: aprobados. No se ejecutaron pruebas de servidor ni se comprobó el render de Minecraft. El pack es Java; queda pendiente su adaptación Bedrock.
