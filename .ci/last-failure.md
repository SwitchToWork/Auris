# Build failure

Run 2, commit 1b95427, 2026-12-05T18:18:36Z

## Kotlin and Java errors

```
e: file:///home/runner/work/Auris/Auris/app/src/main/java/com/music/bitchord/ui/screens/SettingsSheet.kt:1096:29 Unresolved reference 'pal'.
```

## Gradle said

```
* What went wrong:
Execution failed for task ':app:compileDevDebugKotlin'.
> A failure occurred while executing org.jetbrains.kotlin.compilerRunner.btapi.BuildToolsApiCompilationWork
   > Compilation error. See log for more details

* Try:
```

## Failing task

```
> Task :app:compileDevDebugKotlin FAILED
FAILURE: Build failed with an exception.
```
