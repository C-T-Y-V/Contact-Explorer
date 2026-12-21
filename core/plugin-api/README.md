# `:core:plugin-api`

**Layer:** Extension Point Contracts (`android-library`)  
**Package:** `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - Stable extension-point data contracts consumed by all feature plugins and rendered by `:app`.
  - `FeatureDescriptor`, `FeatureCategory`, `ContactActionContribution`, `SelectionActionContribution`, `ToolbarActionContribution`, `ScreenContribution`, and `ServiceContribution`.
- **Boundary Invariants:**
  - Exposes `:core:api` and Compose UI icon/composable primitives (`api` visibility) so `:feature:*` plugins declare UI/domain contributions cleanly without coupling to `:app`.
  - Contains contracts only — zero stateful registries or concrete feature implementations.

## Key Public Contracts
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `FeatureDescriptor`, `FeatureCategory` | Feature catalog metadata & enable/required flags | [ExplorerPlugin.kt](src/main/java/com/example/contactexplorer/plugins/ExplorerPlugin.kt) |
| `ContactActionContribution`, `SelectionActionContribution` | Contextual single-contact & multi-select action slots | [ExplorerPlugin.kt](src/main/java/com/example/contactexplorer/plugins/ExplorerPlugin.kt) |
| `ToolbarActionContribution`, `ScreenContribution` | Overflow menu actions & composable route contributions | [ExplorerPlugin.kt](src/main/java/com/example/contactexplorer/plugins/ExplorerPlugin.kt) |
| `ServiceContribution` | Typed runtime service binding contract | [ExplorerPlugin.kt](src/main/java/com/example/contactexplorer/plugins/ExplorerPlugin.kt) |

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
  end

  :core:plugin-api --> :core:api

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
./gradlew :core:plugin-api:lintDebug :core:plugin-api:compileDebugKotlin :core:plugin-api:graphCheck
```
