# ZELNIX AI — Phase 2, Batch 7

## Scope
Batch 7 adds a feature catalogue, integration status placeholders, and local diagnostics.

## Added source
- `app/src/main/java/com/zelnix/ai/feature/FeatureCapability.kt`
- `app/src/main/java/com/zelnix/ai/feature/FeatureCatalog.kt`
- `app/src/main/java/com/zelnix/ai/ui/feature/FeatureCatalogScreen.kt`
- `app/src/main/java/com/zelnix/ai/integration/IntegrationProvider.kt`
- `app/src/main/java/com/zelnix/ai/ui/integration/IntegrationStatusScreen.kt`
- `app/src/main/java/com/zelnix/ai/diagnostics/DiagnosticReport.kt`
- `app/src/main/java/com/zelnix/ai/ui/diagnostics/DiagnosticsScreen.kt`
- `app/src/test/java/com/zelnix/ai/feature/FeatureCatalogTest.kt`

## Important behaviour
- Planned capabilities are explicitly labelled as planned; they are not presented as working.
- Provider entries default to NOT_CONFIGURED. No account or API connection is fabricated.
- Diagnostics are local catalogue consistency checks, not network, permission, or device checks.
- Screens are composables and must be connected to the app's existing navigation by the next integration step.

## Verification
This batch has not yet been built on an Android runner. Run:
`gradle testDebugUnitTest assembleDebug`
from the repository root after the Gradle environment is available.
