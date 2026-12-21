# `:feature:search`

**Layer:** Isolated Feature (`android-feature`)  
**Package:** `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - `KotlinSearchEngine`: cached multi-field indexer (`ConcurrentHashMap`), alias expansion (`work -> company`, `college -> group`, etc.), prefix/fuzzy Levenshtein matching, and recency/favorite ranking.
  - `SearchFeaturePlugin`: registers `SearchEngine` implementation as service `"search.engine"` in `ExplorerPluginRegistry`.
- **Boundary Invariants:**
  - Zero Android framework (`android.*` / `androidx.*`) imports in Kotlin source code; pure JVM unit-testable.
  - Communicates strictly through `SearchEngine` (`:core:api`) and `ExplorerPlugin` (`:core:plugin-registry`).

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `KotlinSearchEngine` | Indexed fuzzy + alias-aware `SearchEngine` implementation | [SearchFeaturePlugin.kt](src/main/java/com/example/contactexplorer/plugins/SearchFeaturePlugin.kt) |
| `SearchFeaturePlugin` | Plugin service provider registering `"search.engine"` (`id = "search"`) | [SearchFeaturePlugin.kt](src/main/java/com/example/contactexplorer/plugins/SearchFeaturePlugin.kt) |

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
    :feature:search[search]:::android-feature
  end
  subgraph :core
    direction TB
    :core:api[api]:::android-library
    :core:plugin-api[plugin-api]:::android-library
    :core:plugin-registry[plugin-registry]:::android-library
  end

  :core:plugin-api --> :core:api
  :core:plugin-registry --> :core:plugin-api
  :feature:search --> :core:plugin-registry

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
./gradlew :feature:search:testDebugUnitTest :feature:search:lintDebug :feature:search:graphCheck
```
