// SPDX-License-Identifier: GPL-3.0-or-later
import java.util.Properties

plugins {
    id("com.android.application")
}

// La clave de firma está fuera de git, en keystore.properties (véase el
// README).  Sin ese archivo, como en el servidor de F-Droid, que firma con
// su propia clave, la versión release sale sin firmar.
// It is looked for in the project, then in $QUIETCALC_KEYS, then in
// ~/Dropbox/Varios/quietcalc-keys; storeFile is relative to the file's folder.
val keystoreFile = listOfNotNull(
    rootProject.file("keystore.properties"),
    System.getenv("QUIETCALC_KEYS")?.takeIf { it.isNotBlank() }?.let { file(it).resolve("keystore.properties") },
    file(System.getProperty("user.home")).resolve("Dropbox/Varios/quietcalc-keys/keystore.properties"),
).firstOrNull { it.isFile } ?: rootProject.file("keystore.properties")
val keystore = Properties().apply {
    if (keystoreFile.isFile) keystoreFile.inputStream().use { load(it) }
}

// The two passwords may be left out of that file, so that they are not next
// to the key: then they are taken from the desktop keyring (secret-tool),
// only when a release is built. storePassword and keyPassword are kept there
// under service=quietcalc-signing.
fun signingPassword(name: String): String? {
    keystore.getProperty(name)?.takeIf { it.isNotBlank() }?.let { return it }
    if (gradle.startParameter.taskNames.none { "Release" in it }) return null
    return try {
        val p = ProcessBuilder("secret-tool", "lookup", "service", "quietcalc-signing", "key", name)
            .redirectError(ProcessBuilder.Redirect.DISCARD).start()
        // No se muestra nunca, ni en los errores
        val value = p.inputStream.bufferedReader().readText().trim()
        value.takeIf { p.waitFor() == 0 && it.isNotEmpty() }
    } catch (_: java.io.IOException) {
        null                                       // no secret-tool
    } ?: throw GradleException("no $name in $keystoreFile nor in the keyring (see the README)")
}

android {
    namespace = "io.github.nivaca.quietcalc"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.nivaca.quietcalc"
        minSdk = 31
        targetSdk = 36
        versionCode = 11
        versionName = "1.10"
    }

    signingConfigs {
        if (keystoreFile.isFile) {
            create("release") {
                storeFile = keystoreFile.parentFile.resolve(keystore.getProperty("storeFile"))
                storePassword = signingPassword("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = signingPassword("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // F-Droid pide no incluir este bloque, que va cifrado con una clave de Google.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Each test class in a process of its own, as many at once as processors.
    testOptions {
        unitTests.all {
            it.maxParallelForks = Runtime.getRuntime().availableProcessors()
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

// Al final de cada versión release firmada, el APK se copia también a
// dist/ como quietcalc-VERSIÓN.apk, en lugar de los anteriores, para que
// dist/ tenga siempre el más nuevo.  Sin firma (como en F-Droid) no se copia
// nada.
//
// Además, si gpg tiene la clave secreta del proyecto, el APK de dist/ lleva
// una firma OpenPGP aparte (.apk.asc), como los demás programas del autor. La
// clave es SIGNING_KEY, o la que diga la variable QUIETCALC_GPG_KEY; gpg pide
// su contraseña (o la toma de gpg-agent, si la recuerda).  Sin la clave, el
// APK queda solo con su firma de Android.

// The project's OpenPGP key (Nicolas Vaughan, ed25519, 2026), the same as
// that of the author's other programs; its public half is GPG-KEY-quietcalc.asc.
val SIGNING_KEY = "81870643CA221AF90C30554EBE6832CD35994948"

fun run(vararg command: String): Pair<Int, String> {
    val p = ProcessBuilder(*command).redirectErrorStream(true).start()
    val out = p.inputStream.bufferedReader().readText()
    return p.waitFor() to out
}

val distApk = tasks.register("distApk") {
    doLast {
        val version = android.defaultConfig.versionName
        val apk = layout.buildDirectory.file("outputs/apk/release/app-release.apk").get().asFile
        if (!apk.isFile) return@doLast
        val dist = rootProject.file("dist")
        dist.mkdirs()
        dist.listFiles { f ->
            f.name.startsWith("quietcalc-") && (f.name.endsWith(".apk") || f.name.endsWith(".apk.asc"))
        }?.forEach { it.delete() }
        val out = File(dist, "quietcalc-$version.apk")
        apk.copyTo(out, overwrite = true)
        println("dist/${out.name}")

        // F-Droid compila la etiqueta vVERSIÓN y compara su APK con este
        // (compilación reproducible); el APK guarda el commit del que sale,
        // así que solo coincide si se compiló desde la etiqueta, sin cambios.
        val root = rootProject.projectDir.path
        val tag = "v$version"
        val head = try { run("git", "-C", root, "rev-parse", "HEAD").second.trim() } catch (_: java.io.IOException) { "" }
        val tagged = try { run("git", "-C", root, "rev-parse", "--verify", "-q", "$tag^{commit}") } catch (_: java.io.IOException) { 1 to "" }
        val dirty = try { run("git", "-C", root, "status", "--porcelain", "--untracked-files=no").second.isNotBlank() } catch (_: java.io.IOException) { false }
        when {
            tagged.first != 0 ->
                println("Note: there is no tag $tag yet; F-Droid will compare its build of $tag with the APK of that release.")
            tagged.second.trim() != head || dirty ->
                println("WARNING: this APK is not built from the tag $tag" +
                        (if (dirty) " (the work tree has changes)" else "") +
                        ", so it will not match F-Droid's build. For the release, build from $tag.")
            else -> println("Built from the tag $tag.")
        }

        val key = System.getenv("QUIETCALC_GPG_KEY")?.takeIf { it.isNotBlank() } ?: SIGNING_KEY
        val hasKey = try {
            run("gpg", "--batch", "--list-secret-keys", key).first == 0
        } catch (_: java.io.IOException) {
            false                                  // no gpg at all
        }
        if (!hasKey) {
            println("Not signed with OpenPGP: gpg has no secret key $key")
            return@doLast
        }
        val (code, text) = run("gpg", "--batch", "--yes", "--armor", "--local-user", key,
                                "--detach-sign", out.path)
        if (code != 0) throw GradleException("gpg could not sign ${out.name}:\n$text")
        val (ok, check) = run("gpg", "--batch", "--verify", out.path + ".asc", out.path)
        if (ok != 0) throw GradleException("the signature of ${out.name} does not verify:\n$check")
        println("dist/${out.name}.asc")
    }
}
tasks.matching { it.name == "assembleRelease" }.configureEach { finalizedBy(distApk) }
