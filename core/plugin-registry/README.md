# `:core:plugin-registry`

**Layer:** In-Process Plugin Bus (`android-library`)  
**Package:** `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - `ExplorerPlugin` registration lifecycle interface and `ExplorerPluginRegistry` immutable contribution container.
  - Validation guards against duplicate feature IDs, duplicate contribution IDs, or orphan contributions, plus dynamic filtering (`enabled(featureIds)`) and typed service lookup (`service(id, type)`).
- **Boundary Invariants:**
  - Depends strictly on `:core:plugin-api` (`api` visibility so plugins automatically receive contribution models).
  - Never imports concrete `:feature:*` or `:app` implementations.

## Key Public Contracts
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `ExplorerPlugin` | Base contract implemented by every pluggable feature | [ExplorerPluginRegistry.kt](src/main/java/com/example/contactexplorer/plugins/ExplorerPluginRegistry.kt) |
| `ExplorerPluginRegistry` | Validated immutable registry & service locator (`Builder`, `FeatureBuilder`) | [ExplorerPluginRegistry.kt](src/main/java/com/example/contactexplorer/plugins/ExplorerPluginRegistry.kt) |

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
  subgraph :core
    direction TB
    :core:api[api]:::android-library
    :core:plugin-api[plugin-api]:::android-library
    :core:plugin-registry[plugin-registry]:::android-library
  end

  :core:plugin-api --> :core:api
  :core:plugin-registry --> :core:plugin-api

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
./gradlew :core:plugin-registry:lintDebug :core:plugin-registry:compileDebugKotlin :core:plugin-registry:graphCheck
```
