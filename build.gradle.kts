plugins {
    id("com.android.application") version "9.2.0" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.3.2" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false

    id("com.google.protobuf") version "0.9.6" apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}

fun resolvePython3Command(scriptFile: File? = null): List<String> {
    val isWindows = System.getProperty("os.name").lowercase().contains("windows")
    val candidates: List<List<String>> = if (isWindows) {
        listOf(listOf("py", "-3"), listOf("python"), listOf("python3"))
    } else {
        listOf(listOf("python3"), listOf("python"))
    }
    for (candidate in candidates) {
        try {
            val versionProbe = ProcessBuilder(candidate + "--version").redirectErrorStream(true).start()
            val versionOutput = versionProbe.inputStream.bufferedReader().readText()
            if (versionProbe.waitFor() != 0 || !versionOutput.contains("Python 3")) {
                continue
            }
            if (isWindows && scriptFile != null) {
                val openProbe = ProcessBuilder(candidate + scriptFile.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val openOutput = openProbe.inputStream.bufferedReader().readText()
                openProbe.waitFor()
                if (openOutput.contains("can't open file")) {
                    continue
                }
            }
            return candidate
        } catch (_: Exception) {
        }
    }
    return if (isWindows) listOf("py", "-3") else listOf("python3")
}

tasks.register<Exec>("checkUiDesignSystem") {
    group = "verification"
    description = "Checks Compose UI files against the WebToApp design-system debt baseline."
    workingDir = rootDir
    commandLine(
        resolvePython3Command() + listOf(
            ".github/scripts/audit_ui_design_system.py",
            "--enforce-baseline",
            "--allowlist",
            ".github/scripts/ui_design_allowlist.txt",
            "--top",
            "12"
        )
    )
}
