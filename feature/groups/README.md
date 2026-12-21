# `:feature:groups`

**Layer:** Isolated Feature (`android-feature`)  
**Package:** `com.example.contactexplorer.feature.groups` / `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - Group state computations (`GroupStateLogic`: member counts, ungrouped `-1L` filtering, merge validation).
  - Compose group management UI dialogs (`GroupManagerDialog`, `MergeGroupsDialog`, `GroupPickerDialog`).
  - Multi-select bulk move plugin (`BulkGroupPlugin`).
- **Boundary Invariants:**
  - Operates on `:core:api` and `:core:database` entities (`ContactGroup`, `ContactGroupMembership`) without touching `ContactsContract` (`:core:contacts`) or other `:feature:*` modules.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `GroupStateLogic` | Group counts, filtering & merge target validation | [GroupStateLogic.kt](src/main/java/com/example/contactexplorer/feature/groups/GroupStateLogic.kt) |
| `GroupManagerDialog`, `MergeGroupsDialog`, `GroupPickerDialog` | Material 3 Compose group CRUD & picker dialogs | [GroupDialogs.kt](src/main/java/com/example/contactexplorer/feature/groups/GroupDialogs.kt) |
| `BulkGroupPlugin` | Multi-select move-to-group plugin (`id = "groups"`) | [BulkGroupPlugin.kt](src/main/java/com/example/contactexplorer/plugins/BulkGroupPlugin.kt) |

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
    :feature:groups[groups]:::android-feature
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
  :feature:groups --> :core:api
  :feature:groups --> :core:database
  :feature:groups --> :core:plugin-registry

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
./gradlew :feature:groups:lintDebug :feature:groups:compileDebugKotlin :feature:groups:graphCheck
```
