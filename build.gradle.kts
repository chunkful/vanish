import xyz.jpenilla.resourcefactory.paper.PaperPluginYaml
import xyz.jpenilla.runpaper.task.RunServer

plugins {
    id("java")
    alias(libs.plugins.gremlin)
    alias(libs.plugins.minotaur)
    alias(libs.plugins.hangar)
    alias(libs.plugins.resourceFactory.paperConvention)
    alias(libs.plugins.runTask.paper)
    alias(libs.plugins.shadow)
}

group = "net.chunkful"

repositories {
    mavenCentral()
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        name = "helpchat"
        url = uri("https://repo.helpch.at/releases")
    }
    maven {
        name = "scarsz"
        url = uri("https://nexus.scarsz.me/content/groups/public/")
    }
    // Needed for OpenInv - Yuck!
    maven {
        name = "jitpack"
        url = uri("https://jitpack.io")
    }
}

dependencies {
    compileOnly(libs.paper)

    runtimeDownload(libs.dazzleconf.core)
    runtimeDownload(libs.dazzleconf.yaml)
    runtimeDownload(libs.jakarta.inject)
    runtimeDownload(libs.solidinjector)
    runtimeDownload(libs.hikaricp)
    runtimeDownload(libs.caffeine)
    runtimeDownload(libs.driver.mariadb)
    runtimeDownload(libs.driver.postgresql)

    compileOnly(libs.discordsrv)
    compileOnly(libs.openinv)
    compileOnly(libs.placeholderapi)
}

paperPluginYaml {
    main = "net.chunkful.vanish.VanishPlugin"
    loader = "xyz.jpenilla.gremlin.runtime.platformsupport.DefaultsPaperPluginLoader"
    apiVersion = "26.2"
    foliaSupported = true

    dependencies {
        server {
            register("PlaceholderAPI") {
                required = true
                load = PaperPluginYaml.Load.BEFORE
            }
            register("OpenInv") {
                required = false
                load = PaperPluginYaml.Load.BEFORE
            }
            register("DiscordSRV") {
                required = false
                load = PaperPluginYaml.Load.BEFORE
            }
        }
    }

    permissions {
        register("vanish.command") {
            description = "Allows you to use Vanish commands"
        }
        register("vanish.command.setlevel") {
            description = "Allows you to override your vanish level"
        }
        register("vanish.see.<level>") {
            description = "Allows you to see players with a vanish level of <level>"
        }
        register("vanish.use.<level>") {
            description = "Allows you to use vanish with a vanish level of <level>"
        }
        register("vanish.protection.block_place") {
            description = "Allows you to place blocks while vanished"
        }
        register("vanish.protection.block_break") {
            description = "Allows you to break blocks while vanished"
        }
        register("vanish.protection.entity_damage") {
            description = "Allows you to damage entities while vanished"
        }
        register("vanish.protection.player_interact") {
            description = "Allows you to interact with players while vanished"
        }
        register("vanish.protection.player_drop") {
            description = "Allows you to drop items while vanished"
        }
        register("vanish.hostname") {
            description = "Allows you to connect to the server using the vanish hostname"
        }
    }
}

runPaper {
    folia {
        registerTask()
    }
}

tasks {
    runServer {
        minecraftVersion("26.2")
    }
    runPaper {
        downloadPluginsSpec {
            url("https://cdn.modrinth.com/data/Vebnzrzj/versions/kDV5uNjT/LuckPerms-Bukkit-5.5.95.jar")
            url("https://cdn.modrinth.com/data/1UlvXbzL/versions/DtpGKTg8/OpenInv.jar")
            url("https://cdn.modrinth.com/data/lKEzGugV/versions/pIvQcXW8/PlaceholderAPI-2.12.3.jar")
        }
    }
}

tasks.getByName("runFolia", RunServer::class) {
    downloadPlugins {
        url("https://ci.lucko.me/job/LuckPerms-Folia/9/artifact/bukkit/loader/build/libs/LuckPerms-Bukkit-5.5.11.jar")
        url("https://github.com/Jikoo/OpenInv/releases/download/5.1.15/OpenInv.jar")
        url("https://ci.extendedclip.com/job/PlaceholderAPI/212/artifact/build/libs/PlaceholderAPI-2.11.7-DEV-212.jar")
    }
}

tasks.assemble {
    dependsOn(tasks.writeDependencies)
}

configurations.compileOnly {
    extendsFrom(configurations.runtimeDownload.get())
}
configurations.testImplementation {
    extendsFrom(configurations.runtimeDownload.get())
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.compileJava {
    options.release = 25
}

val supportedVersions = listOf("26.2", "26.3", "26.4")

modrinth {
    token = System.getenv("MODRINTH_TOKEN")
    debugMode = System.getenv("CI") != "true"
    projectId = "chunkful-vanish"
    versionType = "release"
    uploadFile.set(tasks.shadowJar)
    gameVersions.set(supportedVersions)
    loaders = listOf("paper", "folia")
    dependencies {
        required.project("placeholderapi")
        optional.project("openinv")
        optional.project("discordsrv")
        optional.project("luckperms")
    }
    syncBodyFrom = file("README.md").readText()

    val tagMessage: String? = System.getenv("CI_COMMIT_TAG_MESSAGE")
    tagMessage?.let {
        changelog.set(it)
    }
}

tasks.modrinth {
    dependsOn(tasks.modrinthSyncBody)
}

hangarPublish {
    publications.register("plugin") {
        version = project.version.toString()
        id = "chunkful-vanish"
        channel = "Release"

        apiKey = System.getenv("HANGAR_TOKEN")

        platforms {
            paper {
                jar = tasks.shadowJar.get().archiveFile
                platformVersions = supportedVersions
                dependencies {
                    hangar("PlaceholderAPI")
                    hangar("OpenInv")
                    url("DiscordSRV", "https://modrinth.com/plugin/discordsrv")
                    url("LuckPerms", "https://luckperms.net")
                }
            }
        }

        pages {
            resourcePage(provider {
                file("README.md").readText()
            })
        }

        val tagMessage: String? = System.getenv("CI_COMMIT_TAG_MESSAGE")
        tagMessage?.let {
            changelog.set(it)
        }
    }
}

tasks.named("publishPluginPublicationToHangar") {
    dependsOn(tasks.named("syncPluginPublicationMainResourcePagePageToHangar"))
}

tasks.register("publish") {
    dependsOn(tasks.build, tasks.modrinth, tasks.publishAllPublicationsToHangar)
}