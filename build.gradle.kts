import java.util.concurrent.atomic.AtomicLong

plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
    id("com.modrinth.minotaur") version "2.10.0"
    id("io.papermc.hangar-publish-plugin") version "0.1.4"
}

group = "com.christian34.survivalgames"
version = "1.5.1"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
    // party plugins (integrations/PartySupport)
    maven("https://repo.alessiodp.com/releases/") { content { includeGroup("com.alessiodp.parties") } }
    maven("https://simonsator.de/repo/") { content { includeGroup("de.simonsator") } }
    // NPC plugins (integrations/NpcSupport), Floodgate (integrations/BedrockForms)
    maven("https://maven.citizensnpcs.co/repo") { content { includeGroup("net.citizensnpcs") } }
    maven("https://repo.fancyinnovations.com/releases") { content { includeGroup("de.oliver") } }
    maven("https://repo.opencollab.dev/main/") { content { includeGroupByRegex("org\\.geysermc.*") } }
    // TAB, EssentialsX, Multiverse (integrations/TabSupport, EssentialsSupport, MultiverseSupport)
    maven("https://jitpack.io") { content { includeGroup("com.github.NEZNAMY") } }
    maven("https://repo.essentialsx.net/releases/") { content { includeGroup("net.essentialsx") } }
    maven("https://repo.onarandombox.com/multiverse-releases") { content { includeGroupByRegex("org\\.mvplugins.*") } }
    // VaultUnlocked API (integrations/EconomySupport)
    maven("https://repo.codemc.io/repository/creatorfromhell/") { content { includeGroup("net.milkbowl.vault") } }
}

// the oldest Paper version the plugin supports, so that it can't use newer API by accident;
// -PpaperApi=<version> compiles against a newer one to find API changes early (the tests use MockBukkit and the API
// of 26.3)
val paperApi = providers.gradleProperty("paperApi").getOrElse("1.21.11-R0.1-SNAPSHOT")

dependencies {
    // Paper API already ships Adventure (incl. MiniMessage + legacy serializer)
    compileOnly("io.papermc.paper:paper-api:$paperApi")
    compileOnly("org.jetbrains:annotations:26.1.0")
    // optional: placeholders for other plugins (integrations/SgExpansion)
    compileOnly("me.clip:placeholderapi:2.12.3")
    // optional: parties join together and play in the same team (integrations/PartySupport)
    compileOnly("com.alessiodp.parties:parties-api:3.2.18")
    compileOnly("de.simonsator:spigot-party-api-for-party-and-friends:1.0.7-RELEASE") { isTransitive = false }
    compileOnly("de.simonsator:Party-and-Friends-MySQL-Edition-Spigot-API:1.6.2-RELEASE") { isTransitive = false }
    // optional: join NPCs (integrations/NpcSupport)
    compileOnly("net.citizensnpcs:citizens-main:2.0.45-SNAPSHOT") { isTransitive = false }
    compileOnly("de.oliver:FancyNpcs:2.11.0") { isTransitive = false }
    // optional: forms instead of chest menus for Bedrock players (integrations/BedrockForms)
    // not transitive: geyser-common contains an old Gson, which would hide the one of Paper
    compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT") { isTransitive = false }
    compileOnly("org.geysermc.cumulus:cumulus:1.1.2") { isTransitive = false }
    // optional: placeholders for MiniMessage texts of other plugins (integrations/SgMiniPlaceholders)
    compileOnly("io.github.miniplaceholders:miniplaceholders-api:3.2.0")
    // optional: TAB doesn't overwrite tab list names, name tags and sidebar in games (integrations/TabSupport)
    compileOnly("com.github.NEZNAMY:TAB-API:6.2.1") { isTransitive = false }
    // optional: god mode, vanish, /back, ... (integrations/EssentialsSupport)
    compileOnly("net.essentialsx:EssentialsX:2.21.2") { isTransitive = false }
    // optional: the worlds of games aren't managed by Multiverse (integrations/MultiverseSupport)
    compileOnly("org.mvplugins.multiverse.core:multiverse-core:5.8.2") { isTransitive = false }
    compileOnly("org.mvplugins.multiverse.inventories:multiverse-inventories:5.3.6") { isTransitive = false }
    // optional: money for kills, wins and games (integrations/EconomySupport); VaultUnlocked (the Vault fork) contains
    // the legacy Vault api (net.milkbowl.vault) and its new one (net.milkbowl.vault2)
    compileOnly("net.milkbowl.vault:VaultUnlockedAPI:2.21") { isTransitive = false }

    implementation("org.incendo:cloud-annotations:2.1.0")
    implementation("org.incendo:cloud-paper:2.0.1")
    implementation("org.incendo:cloud-minecraft-extras:2.0.1")
    // anonymous statistics (bstats.org) and error reports (sentry.io), see Telemetry
    implementation("org.bstats:bstats-bukkit:3.2.1")
    implementation("io.sentry:sentry:8.68.0")

    // tests run the plugin against a mocked Paper server; newer Paper builds than this one can have registries
    // MockBukkit doesn't know yet ("Null JSON element while retrieving ...") - update both together
    testImplementation("io.papermc.paper:paper-api:26.3.build.273-stable")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v26.3:4.134.1")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.jetbrains:annotations:26.1.0")
    testImplementation("me.clip:placeholderapi:2.12.3")
    testImplementation("io.github.miniplaceholders:miniplaceholders-api:3.2.0")
    testImplementation("net.milkbowl.vault:VaultUnlockedAPI:2.21") { isTransitive = false }
    // the database of the statistics (MySQL on the servers, which ship its driver) - H2 speaks its dialect
    testRuntimeOnly("com.h2database:h2:2.5.252")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// the same tests once more on the oldest supported version (Paper api 1.21.11 + MockBukkit v1.21), like WoodCutter
// and EasyPrefix; part of check (and so of build)
val test121: SourceSet = sourceSets.create("test121") {
    java.setSrcDirs(sourceSets.test.get().java.srcDirs)
    resources.setSrcDirs(sourceSets.test.get().resources.srcDirs)
    compileClasspath = sourceSets.main.get().output + compileClasspath
    runtimeClasspath = sourceSets.main.get().output + runtimeClasspath
}
configurations.named(test121.implementationConfigurationName) { extendsFrom(configurations.testImplementation.get()) }
configurations.named(test121.runtimeOnlyConfigurationName) { extendsFrom(configurations.testRuntimeOnly.get()) }
configurations.matching { it.name.startsWith(test121.name) }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("io.papermc.paper:paper-api")).using(module("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT"))
        substitute(module("org.mockbukkit.mockbukkit:mockbukkit-v26.3"))
            .using(module("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.116.3"))
    }
}

tasks {
    processResources {
        // read at configuration time (Task.project at execution time is deprecated)
        val version = project.version.toString()
        inputs.property("version", version)
        filesMatching("plugin.yml") {
            expand("version" to version)
        }
    }
    compileJava {
        options.encoding = Charsets.UTF_8.name()
        options.release = 25
        options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:removal", "-Xlint:unchecked"))
    }
    listOf(compileTestJava, named<JavaCompile>("compileTest121Java")).forEach { compile ->
        compile {
            options.encoding = Charsets.UTF_8.name()
            options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:removal", "-Xlint:unchecked"))
        }
    }

    build {
        dependsOn(shadowJar)
    }

    jar {
        // the shadow jar has no classifier, both writing the same file breaks the validation of the Hangar upload
        archiveClassifier = "plain"
    }

    val test121Task = register<Test>("test121") {
        description = "Runs the tests with Paper 1.21.11."
        group = "verification"
        testClassesDirs = test121.output.classesDirs
        classpath = test121.runtimeClasspath
    }
    check {
        dependsOn(test121Task)
    }

    withType<Test>().configureEach {
        useJUnitPlatform()
        // the update checker doesn't ask GitHub and bStats gets nothing in tests
        systemProperty("sg.offline", "true")
        // the test classes run in several JVMs at once (MockBukkit gives every test its own folders)
        maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
        testLogging {
            events("failed", "skipped")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
        // MockBukkit reports server methods it doesn't implement as skipped tests - they must not pass silently
        val skipped = AtomicLong()
        addTestListener(object : TestListener {
            override fun beforeSuite(suite: TestDescriptor) {}
            override fun afterSuite(suite: TestDescriptor, result: TestResult) {
                if (suite.parent == null) skipped.set(result.skippedTestCount)
            }
            override fun beforeTest(testDescriptor: TestDescriptor) {}
            override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {}
        })
        doLast {
            if (skipped.get() > 0) {
                throw GradleException("${skipped.get()} tests were skipped (MockBukkit: not implemented?) - see build/reports/tests")
            }
        }
    }

    // copies the plugin into the update folder of a local test server (swapped in on its next start, as Windows
    // locks the loaded jar); set serverPluginsDir in the (git-ignored) gradle.properties to enable
    providers.gradleProperty("serverPluginsDir").orNull?.let { pluginsDir ->
        val deployPlugin = register<Copy>("deployPlugin") {
            from(shadowJar)
            into(file(pluginsDir).resolve("update"))
        }
        build {
            finalizedBy(deployPlugin)
        }

        // builds, deploys, starts the test server until it is ready and stops it again;
        // console commands to run in between: -Pcommands="sg debug;plugins"
        register<Exec>("testServer") {
            group = "verification"
            dependsOn(deployPlugin)
            val java = project.extensions.getByType<JavaToolchainService>()
                .launcherFor(java.toolchain).get().executablePath.asFile.absolutePath
            val commands = providers.gradleProperty("commands").orNull
            commandLine(buildList {
                addAll(
                    listOf(
                        "powershell",
                        "-NoProfile",
                        "-ExecutionPolicy",
                        "Bypass",
                        "-File",
                        file("scripts/test-server.ps1").absolutePath
                    )
                )
                addAll(listOf("-ServerDir", file(pluginsDir).parentFile.absolutePath, "-Java", java))
                if (commands != null) addAll(listOf("-Commands", commands))
            })
        }
    }

    shadowJar {
        archiveClassifier = ""
        // relocates the ServiceLoader files of cloud together with the classes
        mergeServiceFiles()
        // the service files of all cloud modules have to reach the transformer to be merged
        filesMatching("META-INF/services/**") {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
        // the annotation processor of cloud-annotations is only needed at compile time
        exclude("META-INF/services/javax.annotation.processing.Processor", "META-INF/gradle/**", "META-INF/maven/**")
        // HotSwap replaces classes with unrelocated IDE-compiled ones, so local dev builds may skip relocation
        if (providers.gradleProperty("relocateLibraries").orNull == "false") {
            doFirst { logger.warn("relocateLibraries=false: libraries are not relocated, do not release this jar") }
            return@shadowJar
        }
        relocate("org.incendo.cloud", "com.christian34.survivalgames.libs.cloud")
        relocate("io.leangen.geantyref", "com.christian34.survivalgames.libs.geantyref")
        // bStats refuses to start unless relocated
        relocate("org.bstats", "com.christian34.survivalgames.libs.bstats")
        relocate("io.sentry", "com.christian34.survivalgames.libs.sentry")
    }
}

// uploads to Modrinth (modrinth, run by .github/workflows/release.yml) and Hangar (publishPluginPublicationToHangar,
// not in the workflow, uploaded by hand);
// -PpublishDryRun only shows what Modrinth would get
val minecraftVersions = listOf("1.21.11", "26.1.1", "26.1.2", "26.2", "26.3")
// the release notes, written by the workflow
val releaseNotes = providers.gradleProperty("releaseNotes").map { file(it).readText() }
    .orElse("See https://github.com/itsthechris07/SurvivalGames/releases")

modrinth {
    // token: MODRINTH_TOKEN environment variable; the project has to exist on Modrinth with this slug
    projectId = "survivalgames-varo"
    versionName = "SurvivalGames $version"
    versionType = "release"
    uploadFile.set(tasks.shadowJar)
    gameVersions.addAll(minecraftVersions)
    loaders.addAll("paper", "purpur")
    detectLoaders = false
    changelog = releaseNotes
    debugMode = providers.gradleProperty("publishDryRun").isPresent
    // the optional integrations available on Modrinth (Citizens isn't, Floodgate only for mod loaders)
    dependencies {
        for (slug in listOf(
            "placeholderapi", "miniplaceholders", "parties", "fancynpcs", "vaultunlocked", "tab-was-taken",
            "essentialsx", "multiverse-core", "multiverse-inventories"
        )) {
            optional.project(slug)
        }
    }
}

hangarPublish {
    publications.register("plugin") {
        // the project has to exist on Hangar with this name
        id = "SurvivalGames"
        version = project.version.toString()
        channel = "Release"
        changelog = releaseNotes
        apiKey = providers.environmentVariable("HANGAR_API_KEY")
        platforms {
            paper {
                jar = tasks.shadowJar.flatMap { it.archiveFile }
                platformVersions = minecraftVersions
                // the optional integrations (Vault = VaultUnlocked on Hangar, Party and Friends isn't there)
                dependencies {
                    for (slug in listOf(
                        "PlaceholderAPI", "MiniPlaceholders", "Parties", "FancyNpcs", "VaultUnlocked", "TAB",
                        "Essentials", "Multiverse-Core", "Multiverse-Inventories", "Floodgate"
                    )) {
                        hangar(slug) { required = false }
                    }
                    url("Citizens", "https://www.spigotmc.org/resources/citizens.13811/") { required = false }
                }
            }
        }
    }
}
