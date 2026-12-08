# Battle Park Defense 0.29.1 — Nekro v44

Basado en el ZIP 0.29.0 (Bloom-Defense--main (51)). Requiere el Resource Pack Java v44.

- 8 poses de reposo, 20 de lanzamiento, 12 de caminata; modelos por identificador, sin alterar el identificador de unidad.
- Giros de la unidad interpolados con límite angular por tick, poses de anticipación y recuperación, partículas de lanzamiento. La primera adquisición puede comenzar directamente en el lanzamiento para no cambiar la cadencia de ataque.
- El multiplicador de altura se aplica también a la previsualización, no a la hitbox ni a las estadísticas.
- Solo Nekro normal recibe las animaciones nuevas; la evolución y demás unidades se mantienen.
- Los ajustes están bajo `units-3d.nekros` en config.yml. El plugin rellena las opciones nuevas mediante sus defaults; no sustituya su config personalizada.
- Compilar con Maven/Java 21 o el workflow GitHub Actions existente. Actualizar el JAR y pack juntos.
