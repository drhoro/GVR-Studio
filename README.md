# GVR Studio

**Android Video Restoration & Enhancement Application**

A professional open-source video restoration app built with Kotlin, Jetpack Compose, and Media3 Transformer.

## Features

- Video import (MP4, MOV, MKV via optional FFmpeg)
- Video preview with frame-exact playback
- Video trimming and cropping
- Color correction
- Noise reduction (Media3 effects)
- Stabilization (future)
- AI-assisted enhancement (optional ONNX module)
- Batch processing (future)
- Resolution and bitrate controls
- Audio preservation
- Export progress and cancellation
- Original source file preservation
- Processing history

## Tech Stack

| Component | Version |
|-----------|---------|
| Minimum SDK | 26 (Android 8.0) |
| Compile SDK | 34 (Android 14) |
| Kotlin | 1.9.22 |
| Gradle | 8.4 |
| Android Gradle Plugin | 8.1.4 |
| Media3 | 1.1.1 |
| Jetpack Compose | 1.5.4 |
| Navigation | 2.7.4 |

## Build

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

## Architecture

- Single Activity with Navigation Compose
- Media3 Transformer for video processing
- Room for processing history (future)
- WorkManager for background exports

## License

Apache License 2.0 - see [LICENSE](LICENSE)

## Contributing

PRs welcome for bug fixes and enhancements.