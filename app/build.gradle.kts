import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.AbstractInsnNode
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.LdcInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.konan.properties.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
}

// Aubade fork: every fork-only build change lives in this file, app/src/fork/ and fork/.
// Only the foss flavor, own application id and signing key, release APK also copied to outputs/apk/release/.
// Signing: keystore.properties at the repository root (see keystore.properties_sample), otherwise
// ~/.android/aubade-release.properties, otherwise the SIGNING_* environment variables below.
val keystorePropertiesFile: File = rootProject.file("keystore.properties").takeIf { it.exists() }
    ?: File(System.getProperty("user.home"), ".android/aubade-release.properties") // Aubade fork
// Aubade numbering lives in fork/version.properties, so upstream version bumps merge cleanly.
val forkVersion = Properties().apply {
    FileInputStream(rootProject.file("fork/version.properties")).use { load(it) }
}
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

fun hasSigningVars(): Boolean {
    return providers.environmentVariable("SIGNING_KEY_ALIAS").orNull != null
            && providers.environmentVariable("SIGNING_KEY_PASSWORD").orNull != null
            && providers.environmentVariable("SIGNING_STORE_FILE").orNull != null
            && providers.environmentVariable("SIGNING_STORE_PASSWORD").orNull != null
}

android {
    compileSdk = project.libs.versions.app.build.compileSDKVersion.get().toInt()

    defaultConfig {
        applicationId = project.property("APP_ID").toString()
        minSdk = project.libs.versions.app.build.minimumSDK.get().toInt()
        targetSdk = project.libs.versions.app.build.targetSDK.get().toInt()
        versionName = project.property("VERSION_NAME").toString()
        versionCode = project.property("VERSION_CODE").toString().toInt()
        setProperty("archivesBaseName", "clock-$versionCode")
        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            register("release") {
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
            }
        } else if (hasSigningVars()) {
            register("release") {
                keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").get()
                storeFile = file(providers.environmentVariable("SIGNING_STORE_FILE").get())
                storePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD").get()
            }
        } else {
            logger.warn("Warning: No signing config found. Build will be unsigned.")
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePropertiesFile.exists() || hasSigningVars()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    flavorDimensions.add("variants")
    productFlavors {
        register("core")
        register("foss") {
            // Aubade fork: own id and numbering; the namespace (R class) stays org.fossify.clock.
            // Fossify Commons' package name checks are patched at build time (CommonsPackageCheckPatch).
            applicationId = "io.github.tdebuilt.aubade"
            versionCode = forkVersion.getProperty("code").toInt()
            versionName = forkVersion.getProperty("name")
        }
        register("gplay")
    }

    sourceSets {
        getByName("main").java.srcDirs("src/main/kotlin")
        getByName("foss").res.srcDirs("src/fork/res") // Aubade fork
        getByName("foss").java.srcDirs("src/fork/kotlin") // Aubade fork
        getByName("test").java.srcDirs("src/fork/test") // Aubade fork
    }

    compileOptions {
        val currentJavaVersionFromLibs =
            JavaVersion.valueOf(libs.versions.app.build.javaVersion.get())
        sourceCompatibility = currentJavaVersionFromLibs
        targetCompatibility = currentJavaVersionFromLibs
    }

    dependenciesInfo {
        includeInApk = false
    }

    androidResources {
        @Suppress("UnstableApiUsage")
        generateLocaleConfig = true
    }

    tasks.withType<KotlinCompile> {
        compilerOptions.jvmTarget.set(
            JvmTarget.fromTarget(project.libs.versions.app.build.kotlinJVMTarget.get())
        )
    }

    namespace = project.property("APP_ID").toString()

    lint {
        checkReleaseBuilds = false
        abortOnError = true
        warningsAsErrors = false
        baseline = file("lint-baseline.xml")
        lintConfig = rootProject.file("lint.xml")
    }

    // Aubade fork: the store screenshots are rendered on the JVM by Robolectric, only on request (-Pscreenshots).
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED", "--add-opens=java.base/java.io=ALL-UNNAMED")
            it.systemProperty("screenshots", if (project.hasProperty("screenshots")) "on" else "off")
            // One JVM per language, and no build cache, which would skip writing the images.
            if (project.hasProperty("screenshots")) {
                it.setForkEvery(1)
                it.outputs.upToDateWhen { false }
                it.outputs.cacheIf { false }
            }
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }
}

detekt {
    baseline = file("detekt-baseline.xml")
    config.setFrom("$rootDir/detekt.yml")
    buildUponDefaultConfig = true
    allRules = false
}

dependencies {
    implementation(libs.fossify.commons)

    implementation(libs.bundles.lifecycle)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.preference)
    implementation(libs.kotlinx.coroutines)
    implementation(libs.numberpicker)
    implementation(libs.autofittextview)
    implementation(libs.eventbus)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.bundles.room)
    ksp(libs.androidx.room.compiler)
    detektPlugins(libs.compose.detekt)
    testImplementation("junit:junit:4.13.2") // Aubade fork: unit tests of the fork code
    testImplementation("org.robolectric:robolectric:4.17") // Aubade fork: store screenshots
}

// Aubade fork: only the foss flavor is built.
androidComponents {
    beforeVariants { variant ->
        if (variant.productFlavors.none { it.second == "foss" }) variant.enable = false
    }
    onVariants { variant ->
        variant.instrumentation.transformClassesWith(
            CommonsPackageCheckPatch::class.java,
            InstrumentationScope.ALL,
        ) {}
    }
}

/**
 * Aubade fork: Fossify Commons treats any package name outside org.fossify.* as a fake build. It then
 * shows a "fake version" dialog over random screens, the alarm screen included, and closes the color
 * picker after 50 launches. This rewrites, in Commons' classes, each `packageName.startsWith("org.fossify.")`
 * into `startsWith("")`, which is always true. Other uses of the string are left alone, and so is
 * AboutActivity, which would otherwise show Fossify's contact address. The build fails if
 * BaseSimpleActivity, where the dialog lives, has nothing to rewrite: a new Commons moved the check.
 */
abstract class CommonsPackageCheckPatch : AsmClassVisitorFactory<InstrumentationParameters.None> {
    override fun isInstrumentable(classData: ClassData): Boolean =
        classData.className.startsWith("org.fossify.commons.") &&
            classData.className != "org.fossify.commons.activities.AboutActivity"

    override fun createClassVisitor(classContext: ClassContext, nextClassVisitor: ClassVisitor): ClassVisitor =
        CommonsPackageCheckVisitor(nextClassVisitor)
}

class CommonsPackageCheckVisitor(private val next: ClassVisitor) : ClassNode(Opcodes.ASM9) {
    private val prefixes = setOf("org.fossify.", "org.fossify")

    override fun visitEnd() {
        super.visitEnd()
        var rewritten = 0
        for (method in methods) {
            for (insn in method.instructions) {
                if (insn is LdcInsnNode && insn.cst in prefixes && comparesPackageName(insn)) {
                    insn.cst = ""
                    rewritten++
                }
            }
        }
        if (name == "org/fossify/commons/activities/BaseSimpleActivity" && rewritten == 0) {
            throw GradleException("Aubade fork: no Fossify Commons package check found in BaseSimpleActivity")
        }
        accept(next)
    }

    /** True when [ldc] is the prefix argument of startsWith() called on getPackageName(). */
    private fun comparesPackageName(ldc: LdcInsnNode): Boolean {
        val call = generateSequence(ldc.next) { it.next }.filterIsInstance<MethodInsnNode>().firstOrNull()
        val isStartsWith = call?.owner == "kotlin/text/StringsKt" &&
            (call.name == "startsWith" || call.name == "startsWith\$default")
        val receiver = generateSequence<AbstractInsnNode>(ldc.previous) { it.previous }
            .filterIsInstance<MethodInsnNode>()
            .take(2)
            .any { it.name == "getPackageName" }
        return isStartsWith && receiver
    }
}

// Aubade fork: a flavored build writes the APK to outputs/apk/foss/release/; also copy it to the
// unflavored outputs/apk/release/app-release.apk that publishing scripts expect.
val forkCopyReleaseApk = tasks.register<Copy>("forkCopyReleaseApk") {
    from(layout.buildDirectory.dir("outputs/apk/foss/release")) { include("*.apk") }
    into(layout.buildDirectory.dir("outputs/apk/release"))
    rename { "app-release.apk" }
}
tasks.matching { it.name == "assembleRelease" }.configureEach { finalizedBy(forkCopyReleaseApk) }
