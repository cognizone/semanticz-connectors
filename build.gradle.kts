import pl.allegro.tech.build.axion.release.domain.VersionConfig

apply(plugin = "pl.allegro.tech.build.axion-release")

configure<VersionConfig> {
    tag {
        prefix.set("v")
        versionSeparator.set("")
    }
    nextVersion {
        suffix.set("SNAPSHOT")
        separator.set("-")
    }
}

version = the<VersionConfig>().version
