# RetroGrid

RetroGrid restores the classic OptiFine-style Video Settings layout in **OneClient for Minecraft 1.8.9**. It changes where the settings appear, not what renders the game. Argentum's renderer stays active, and the menu reads and applies the same settings as Argentum, its add-ons, and Minecraft.

## What changes

- **Video Settings** opens a classic two-column menu. **Quality**, **Details**, and **Other** follow the OptiFine reference order for options this setup actually supports. Unsupported switches are omitted, not faked.
- **Performance** uses Argentum's settings. **Animations** groups the global Particles selector with seven individual particle toggles. Particle Culling and Fast Particles remain in Performance.
- **Shader Packs** sits beside Resource Packs in Options and opens SigmaShaders' existing picker when installed. Super Secret Settings moves underneath Resource Packs; Snooper is removed if present.
- **Original Menu** opens Argentum's unmodified settings screen, including controls that aren't mirrored in RetroGrid. You can also launch with `-Dretrogrid.originalMenu=true` to bypass the replacement Video Settings screen.

RetroGrid doesn't install OptiFine, bundle its code or assets, replace a renderer, or require editing your existing mods. Settings still save through their original owners. The exception is RetroGrid's own **Other → Weather** switch: it defaults to on and affects private single-player worlds only, not LAN or multiplayer. The vanilla **Use VBOs** switch does not control Argentum's chunk renderer.

## Install

1. Use a OneClient **Minecraft 1.8.9 (Ornithe/Fabric)** instance with Argentum already installed.
2. Place `RetroGrid-1.1.5+1.8.9-ornithe.jar` in that instance's `mods` folder. Keep only one RetroGrid version installed; leave Argentum and your other mods in place.
3. Open **Options → Video Settings**. Remove only the RetroGrid JAR if you want the stock layout back.

The 1.1.5 build was tested in OneClient with Argentum **1.0.3-beta.11** (region-index-guard-v3), Argentum Extras **1.1.0-visual merged v3**, SigmaShaders **1.0.1** (JAR filename), and OneConfig **1.12.1**. RetroGrid does not link to OneConfig APIs. Other versions of this stack have not been verified.

## Build and verify

This repository contains RetroGrid's source, resources, build script, and offline checks. Third-party JARs are not included. Use Bash, Python 3, and a JDK with Java 21 or newer support (the build script was tested with Java 25). Supply a Minecraft 1.8.9 Ornithe Gen2 mapped game JAR, Fabric Loader, Mixin, the compatible Celeritas JAR used by Argentum, and LWJGL libraries on the build classpath. Use the mapping namespace that matches the class names imported by the source.

```bash
export JAVA_HOME=/path/to/jdk
export RETROGRID_CP='/path/to/game-gen2.jar:/path/to/loader.jar:/path/to/mixin.jar:/path/to/celeritas.jar:/path/to/lwjgl.jar:/path/to/lwjgl-opengl.jar'
bash build.sh
```

Add any additional LWJGL JAR required by your matching stack to `RETROGRID_CP`. The script also accepts an optional `ECJ_JAR` in place of `javac`. Output: `build/out/RetroGrid-1.1.5+1.8.9-ornithe.jar`.

For the offline checks, add ASM and ASM Tree to the test classpath and run the verifier with the exact game and mod JARs you want to check:

```bash
testcp="build/classes:/path/to/asm.jar:/path/to/asm-tree.jar"
"$JAVA_HOME/bin/javac" --release 21 -cp "$testcp" -d build/test tests/Verify.java
"$JAVA_HOME/bin/java" -cp "build/test:$testcp" dev.tenshi.retrogrid.Verify \
  /path/to/game-gen2.jar /path/to/Argentum.jar /path/to/SigmaShaders.jar \
  /path/to/celeritas.jar build/out/RetroGrid-1.1.5+1.8.9-ornithe.jar
```

The verifier checks menu placement, hook targets, the original apply path, and the standalone JAR. It does not replace testing inside OneClient.
