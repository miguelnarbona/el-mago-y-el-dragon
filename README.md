El Mago y el Dragón (Android 11+ / Kotlin)
Videojuego nativo de acción, exploración no lineal, plataformas 2D y hechicería táctica diseñado en Kotlin puro para Android 11 (API 30) o superior en orientación horizontal (Landscape), inspirado en los clásicos de fantasía retro (The Wizard) con combate en tiempo real, gestión de maná y fatiga, habitaciones secretas, duelos contra dragones guardianes, guardado completo de partida y ranking competitivo en línea.


Arquitectura Técnica y Decisiones de Ingeniería
Motor 2D Nativo de Alto Rendimiento (SurfaceView + Bucle Dedicado):
Implementado mediante un hilo dedicado (GameLoopThread) con control preciso de deltaTime (dt acotado a 0.05s para evitar túneles en colisiones) y objetivo estable de 60 FPS usando SurfaceHolder.lockHardwareCanvas().
Renderizado procedural por capas con paralaje dinámico, iluminación atmosférica de antorchas, partículas reactivas, siluetas distintivas de personajes/criaturas y HUD táctil translúcido sin dependencias de motores pesados externos.
Máquina de Estados y Separación de Responsabilidades:
GameState: MAIN_MENU, PLAYING, PAUSED, DRAGON_INTRO, VICTORY_LEVEL, PRINCESS_RESCUED, GAME_OVER, LEADERBOARD.
WorldEngine: Física 2D (gravedad, fricción, plataformas sólidas y semitravesables), detección de colisiones AABB, transición entre salas interconectadas, muros falsos/frágiles, llaves arcanas y hechizos desbloqueables.
WizardEntity & FatigueSystem: Control de HP, Maná, Poder Arcano y Fatiga (0..100). Abusar de hechizos pesados frente a enemigos menores penaliza velocidad, salto, regeneración de maná y resistencia frente al Dragón.
BestiaryAI: Comportamientos diferenciados para Elfos (ágiles y proyectiles rápidos), Enanos (guardia frontal blindada que exige flanqueo o ruptura), Trolls (tanques de alto HP que inducen gasto excesivo de maná) y Huargos (embestidas agresivas).
DragonBoss: Jefe de nivel con telegrafía visual clara, aliento de fuego, lluvia de meteoros, embestida aérea y evaluación previa del estado del mago (fatiga, maná, llaves y poder), incluyendo sistema de 3 reintentos con penalización progresiva de poder acumulado.
Audio Procedural Chiptune y Háptica (VibratorManager API 31+ / Vibrator API 30):
RetroAudioEngine: Síntesis PCM en tiempo real mediante AudioTrack (ondas cuadrada, triangular y ruido blanco) para efectos retro (disparos arcanos, saltos, secretos descubiertos, fatiga y rugidos de dragón) sin requerir archivos .mp3/.wav externos.
HapticFeedbackManager: Uso de VibratorManager en API 31+ con respaldo nativo a Vibrator + VibrationEffect en API 30 para pulsos táctiles calibrados sin pérdida de fidelidad háptica.
Persistencia Local y Ranking Online (SharedPreferences + JSON):
Guardado instantáneo del estado completo (nivel, sala, coordenadas (x, y), HP, maná, fatiga, poder, llaves, hechizos, puertas/secretos abiertos y puntuación).
Cliente HTTP nativo (HttpURLConnection con respaldo/caché local offline y tabla competitiva sincronizable) para competir por Mayor Nivel, Mayor Puntuación y Mayor Poder.


Estructura del Proyecto
EL MAGO Y EL DRAGON/
├── .github/
│   └── workflows/
│       └── build-apk.yml
├── gradle/
│   └── wrapper/
│       └── gradle-wrapper.properties
├── app/
│   ├── build.gradle.kts
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml
│           ├── java/com/elmago/dragon/
│           │   ├── MainActivity.kt
│           │   ├── audio/
│           │   │   ├── HapticFeedbackManager.kt
│           │   │   └── RetroAudioEngine.kt
│           │   ├── data/
│           │   │   ├── GamePersistenceManager.kt
│           │   │   └── OnlineLeaderboardService.kt
│           │   ├── engine/
│           │   │   ├── GameLoopThread.kt
│           │   │   ├── GameState.kt
│           │   │   ├── GameSurfaceView.kt
│           │   │   ├── InputController.kt
│           │   │   └── WorldEngine.kt
│           │   ├── model/
│           │   │   ├── Entities.kt
│           │   │   ├── LevelModels.kt
│           │   │   └── SaveData.kt
│           │   ├── render/
│           │   │   └── WorldRenderer.kt
│           │   └── world/
│           │       └── CastleLevelFactory.kt
│           └── res/
│               └── values/
│                   ├── strings.xml
│                   └── themes.xml
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── README.md


Cómo Subir a GitHub y Compilar el .apk Automáticamente
Descarga todos los archivos de la carpeta EL MAGO Y EL DRAGON desde Google Drive manteniendo la jerarquía de directorios.
En la raíz del proyecto local, ejecuta:

git init
git add .
git commit -m "feat: proyecto completo El Mago y el Dragon Android 12+"
git branch -M main
git remote add origin https://github.com/<TU_USUARIO>/el-mago-y-el-dragon.git
git push -u origin main

Ve a la pestaña Actions en tu repositorio de GitHub:
El workflow Build Android APK (.github/workflows/build-apk.yml) se ejecutará automáticamente con JDK 17 y el Android SDK.
Descarga el artefacto el-mago-y-el-dragon-debug-apk (y opcionalmente el-mago-y-el-dragon-release-unsigned-apk) desde la sección Artifacts de la ejecución completada.
