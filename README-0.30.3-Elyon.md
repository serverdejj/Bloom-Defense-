# Battle Park Defense 0.30.3 — Correcciones de Elyon

Usar con Resource Pack Java v50. Mantener los YAML y players.yml. Las compras no tienen límite individual, aunque existan valores antiguos de per-player. Se mantienen stock, ventas, precio, saldo y capacidad de colección. El límite de colocación en partida no cambia.

- /bloom exclusiva escala elyon 2.8: cambia la escala del lobby, persiste en exclusive.yml y reconstruye el holograma y la interacción.
- /bloom exclusiva info elyon: muestra el stock, precio, escala y compras ilimitadas.
- /bloom exclusiva limite elyon 0: mensaje de compatibilidad; ya no hace falta.
- Se migran una vez las escalas antiguas por defecto 1.7/2.2 a 2.8. Las demás se conservan.
- config.yml: units-3d.elyon.initial-display-scale (1.55), max-display-scale (1.75). Sustituyen el multiplicador anterior para Elyon, sin afectar las demás unidades.
- Se corrige el anclaje vertical, la deriva de giro, la altura de etiquetas y la escala desigual de los previews de v50.
- El modelo y las estadísticas no se modifican. Requiere compilación y pruebas reales.
