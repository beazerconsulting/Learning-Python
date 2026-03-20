# Pong for Android

A classic Pong game for Android written in Kotlin using a custom `View` with a `Handler`-based game loop.

## Features

- **Player vs CPU** — swipe your finger to control the bottom (cyan) paddle
- **AI opponent** — CPU controls the top (red) paddle with simulated reaction delay
- **Speed escalation** — ball speeds up slightly on each paddle hit (capped at max speed)
- **Angle control** — where you hit the ball on the paddle affects its bounce angle
- **Score tracking** — first to 7 points wins
- **Pause / Resume** — auto-pauses when the app goes to background
- **Fullscreen immersive** mode for a clean game view

## Project Structure

```
PongGame/
├── app/
│   └── src/main/
│       ├── java/com/example/ponggame/
│       │   ├── MainActivity.kt      # Activity lifecycle + fullscreen setup
│       │   └── PongGameView.kt      # All game logic and rendering
│       ├── res/
│       │   └── values/
│       │       ├── strings.xml
│       │       └── themes.xml
│       └── AndroidManifest.xml
├── build.gradle
├── settings.gradle
└── gradle.properties
```

## How to Build

1. Open the `PongGame/` folder in **Android Studio**
2. Let Gradle sync finish
3. Run on a device or emulator (minSdk 24, targetSdk 34)

## Controls

| Action | Control |
|--------|---------|
| Start game | Tap the screen |
| Move paddle | Drag finger left/right |
| Pause | App goes to background |
| Resume | Return to app |
| Restart after game over | Tap the screen |
