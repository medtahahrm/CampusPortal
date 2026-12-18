# Règles R8 pour la version release.
# Les composants déclarés dans le manifeste (activités, services, providers, receivers)
# et les vues personnalisées utilisées dans les layouts sont conservés automatiquement par AGP.

# Supprime les logs de débogage dans la version publiée
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
