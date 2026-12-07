# Battle Park Defense 0.29.0 — Nekros

- Nekros mítico y evolución cosmética: modelos de cubos con texturas propias, cuatro cuadros de combate/reposo, dos de movimiento, iconos y previsualizaciones.
- Costos y daños por nivel, cambio gratuito de modo, objetivo fijo, daño en área, escudo compartido de cuatro impactos tras 2000 de daño real. Mientras exista un escudo no se acumula carga adicional. Límite conjunto de una unidad por jugador.
- Probabilidades individuales de caja 0.05/0.25/1%. La distribución restante se normaliza. Maestría: 2250 eliminaciones y 450000 de daño (requisitos míticos existentes; no garantizan una duración exacta). Evolución no incluida en cajas. Venta: 500 SC.
- Sonidos de misiones y ajuste horizontal de flores; requiere pack Java v36.
- Actualización: conservar los archivos YAML y players.yml actuales. El plugin incorpora defaults y migra el pool mítico una vez. Hacer copia de seguridad antes de actualizar. No sustituir configuraciones personalizadas por archivos de ejemplo.
- Compilar mediante GitHub Actions o Maven con JDK 21 y Paper API 1.21.11. No se ha ejecutado una prueba de servidor ni compilación Maven en este entorno.
- Prueba administrativa: /bloom planta give <jugador> nekros 1 y /bloom planta give <jugador> nekros_evolucionado 1. Equipar, entrar a una partida, probar ambos modos, mejoras, escudo y límite.
