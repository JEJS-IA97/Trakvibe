# Roadmap de TrakVibe

Orden propuesto para continuar el reproductor local. La búsqueda queda primero; los elementos marcados como **Ya existe** se conservan y se pulen, no se duplican.

## 1. Encontrar música rápido

- [x] **Búsqueda local** por título, artista, álbum y nombre de archivo, con resultados mientras se escribe.
- [ ] Historial de búsquedas, sugerencias recientes y acción para borrar el historial.
- [ ] Acciones desde cada resultado: reproducir, reproducir a continuación, añadir a cola, favorito y añadir a playlist.
- [ ] Vistas de biblioteca para canciones, álbumes, artistas, playlists y carpetas.
- [x] Ordenar por título, artista, álbum y duración; cambiar entre orden ascendente y descendente.
- [x] Usar `Music/` como carpeta inicial y conservar la carpeta que el usuario seleccione.
- [ ] Ordenar por más recientes o más reproducidas y añadir filtros por favoritos.

## 2. Control de reproducción y cola

- [ ] Cola visible con reordenamiento por arrastre y opción de quitar canciones.
- [ ] Varias colas independientes y posibilidad de guardar/restaurar una instantánea.
- [ ] Ecualizador de 5 o 10 bandas con presets y control de graves/agudos, conectado al motor de audio.
- [ ] Control de velocidad de reproducción.
- [ ] Revisar reproducción gapless con álbumes y archivos compatibles.
- [ ] **Temporizador de apagado — Ya existe:** ampliar opciones y permitir detener al terminar la canción o el álbum.
- [ ] **Notificación y controles de pantalla bloqueada — Ya existe:** revisar estados, carátula y acciones.
- [ ] **Widget de reproducción — Ya existe:** pulir tamaños, carátula y controles.
- [ ] **Forma de onda de la pista — Ya existe:** conservar el componente de waveform y mejorar su integración visual.

## 3. Acciones sobre una canción

- [ ] Menú de canción con compartir, cola, playlists, favorito y detalles.
- [ ] Editar título, artista, álbum y carátula; guardar los cambios en el archivo cuando Android lo permita.
- [ ] Ocultar archivos o carpetas de la biblioteca y restaurar su visibilidad.
- [ ] Papelera de eliminados recientemente con recuperación antes del borrado definitivo.
- [ ] Establecer tono de llamada mediante el flujo del sistema Android y con permiso explícito.

## 4. Personalización y ajustes

- [ ] Tema Material You: claro/oscuro, color dinámico del sistema y opción de tomar acentos de la carátula.
- [ ] Ajustes de notificaciones y comportamiento de reproducción.
- [ ] **Temporizador — Ya existe:** mover y presentar sus opciones desde el menú superior del reproductor.
- [ ] Preferencias para biblioteca, carpetas excluidas, orden y pantalla inicial.

## 5. Historial y respaldo

- [ ] Conteo de reproducciones, tiempo escuchado, historial y canciones/artistas más reproducidos.
- [ ] Exportar estadísticas o listas de reproducción.
- [ ] Respaldo local de playlists y ajustes; restauración desde un archivo.
- [ ] Respaldo en la nube solo como opción posterior, con cuenta y consentimiento.

## 6. Mejoras avanzadas

- [ ] Crossfade configurable entre canciones.
- [ ] ReplayGain o normalización de volumen, si los metadatos de los archivos lo permiten.
- [ ] Android Auto, con controles y biblioteca aptos para el coche.
- [ ] Scrobbling opcional a Last.fm o ListenBrainz, con conexión y privacidad configurables.

## Estado y alcance

TrakVibe reproduce música local. La búsqueda propuesta consulta la biblioteca del teléfono; no incluye resultados de YouTube, SoundCloud u otros servicios de streaming. Las funciones que modifican, ocultan, borran o respaldan archivos deben respetar los permisos y selectores de Android.
