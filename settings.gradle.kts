pluginManagement {
    repositories {
        google { content { includeGroupByRegex("androidx[.].*");includeGroupByRegex("com[.]android.*");includeGroupByRegex("com[.]google[.](android|testing).*") } }
        mavenCentral()
        
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { includeGroupByRegex("androidx[.].*");includeGroupByRegex("com[.]android.*");includeGroupByRegex("com[.]google[.](android|testing).*") } }
        mavenCentral()
    }
}

rootProject.name = "Stenograf"
include(":app")
