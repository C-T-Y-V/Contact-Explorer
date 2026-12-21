# `:feature:ai`

**Layer:** Isolated Feature (`android-feature`)  
**Package:** `com.example.contactexplorer.feature.ai` / `com.example.contactexplorer.data` / `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - `OfflineIntelligence`: deterministic on-device duplicate detection (`findDuplicateGroups`, `duplicateGroups`), keyword clustering (`detectKeywordClusters`), and contact rank scoring (`contactRankScore`).
  - `CategorizeKeywordsUseCase`: Clean Architecture domain partitioner (`KeywordCategorizerBoard`, `KeywordGroupStatus`) keeping `PENDING`/`PARTIAL` suggestions at the top and moving `GROUPED` items to the bottom.
  - `KeywordCategorizerDialog` (Compose dialog with side scroll rail) and `AiFeaturePlugin`.
- **Boundary Invariants:**
  - 100% offline heuristics — zero network calls or external ML SDK dependencies.
  - Never imports other `:feature:*` modules; communicates with `:app` via `AiFeaturePlugin` and domain contracts.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `OfflineIntelligence` | Duplicate matcher, phone normalizer & cluster extractor | [OfflineIntelligence.kt](src/main/java/com/example/contactexplorer/data/OfflineIntelligence.kt) |
| `CategorizeKeywordsUseCase` | Clean Arch cluster sorter & group-coverage classifier | [CategorizeKeywordsUseCase.kt](src/main/java/com/example/contactexplorer/feature/ai/domain/CategorizeKeywordsUseCase.kt) |
| `KeywordCategorizerDialog` | Interactive Compose keyword grouping dialog | [KeywordCategorizerDialog.kt](src/main/java/com/example/contactexplorer/feature/ai/KeywordCategorizerDialog.kt) |
| `AiFeaturePlugin` | Toolbar action & intelligence entry plugin (`id = "ai"`) | [AiFeaturePlugin.kt](src/main/java/com/example/contactexplorer/plugins/AiFeaturePlugin.kt) |

## Module dependency graph

<!--region graph-->
```mermaid
---
config:
  layout: elk
  elk:
    nodePlacementStrategy: SIMPLE
---
graph TB
  subgraph :feature
    direction TB
    :feature:ai[ai]:::android-feature
  end
  subgraph :core
    direction TB
    :core:api[api]:::android-library
    :core:database[database]:::android-library
    :core:plugin-api[plugin-api]:::android-library
    :core:plugin-registry[plugin-registry]:::android-library
  end

  :core:database --> :core:api
  :core:plugin-api --> :core:api
  :core:plugin-registry --> :core:plugin-api
  :feature:ai --> :core:api
  :feature:ai --> :core:database
  :feature:ai --> :core:plugin-registry

classDef android-application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef android-feature fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

<details><summary>Graph legend</summary>

```mermaid
graph TB
  application[application]:::android-application
  feature[feature]:::android-feature
  library[library]:::android-library
  jvm[jvm]:::jvm-library

  application -. implementation .-> feature
  library -- api --> jvm

classDef android-application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef android-feature fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

</details>
<!--endregion-->

## Verification
```bash
./gradlew :feature:ai:testDebugUnitTest :feature:ai:lintDebug :feature:ai:graphCheck
```
