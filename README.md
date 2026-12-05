# MCTradingPartners

NeoForge mod scaffold for Minecraft **1.21.1**. Same toolchain pin as [MCMessageEvents](../MCMessageEvents): ModDevGradle 2.0.148, NeoForge 21.1.251, Java 21.

---

## Requirements

| Item | Version |
|------|---------|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.251+ (build pin in `gradle.properties`) |
| Java (dev) | 21 |

## Building

```bat
gradlew.bat build
```

Dev runs:

```bat
gradlew.bat runClient
gradlew.bat runServer
```

If HTTPS fails with a PKIX certificate error on Windows:

```powershell
$env:JAVA_TOOL_OPTIONS="-Djavax.net.ssl.trustStoreType=Windows-ROOT"
.\gradlew.bat build
```

## License

All Rights Reserved (see `mod_license` in `gradle.properties`).
