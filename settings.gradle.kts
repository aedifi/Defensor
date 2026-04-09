rootProject.name = "Defensor"

val beneficiumDir = providers.gradleProperty("beneficiumDir")
        .orElse("../Beneficium1")
        .get()

if (file(beneficiumDir).exists()) {
    includeBuild(beneficiumDir)
}
