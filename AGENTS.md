# Instructions FrigoFlow

- Kotlin et Jetpack Compose avec Material 3 ; une seule Activity.
- Suivre Navigation 3 et Room 3 comme presentes dans les cours fournis.
- Verifier les versions compatibles avant de modifier Gradle ; centraliser les versions dans libs.versions.toml.
- Separer navigation, UI, ViewModel et repositories. Aucun acces DAO ou reseau dans les composables.
- Exposer des StateFlow en lecture seule ; collecter avec collectAsStateWithLifecycle.
- Conserver les saisies utiles lors des recreations avec SavedStateHandle ou rememberSaveable selon leur portee.
- Entites et DAO dans data/local ; les ecrans recoivent des modeles metier.
- Room utilise KSP, des DAO suspend ou Flow et un schema exporte versionne.
- Rediger et valider docs/donnees.md avant d'implementer la base.
- Ne pas utiliser allowMainThreadQueries ou de migration destructive.
- Demander les permissions au moment de l'action et offrir une issue utilisable en cas de refus.
- Stocker les textes visibles dans les ressources Android.
- Aucune cle, aucun keystore ou local.properties dans Git.
- Documenter les decisions, erreurs constatees et verifications reelles dans AI_LOG.md.
- Ne jamais declarer un build, un test ou un scenario manuel reussi sans execution.
- Une fois le wrapper cree : compiler avec gradlew.bat assembleDebug, tester avec gradlew.bat testDebugUnitTest et verifier gradlew.bat lintDebug.
