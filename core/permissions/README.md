# `:core:permissions`

**Layer:** Runtime Security & Permission Inspector (`android-library` leaf module)  
**Package:** `com.example.contactexplorer.permissions`

## Responsibility & Boundary Contract
- **Owns:**
  - Centralized non-mutating runtime permission snapshots (`ContactPermissionState`) via `ContactPermissions`.
  - Checks `READ_CONTACTS`, `WRITE_CONTACTS`, `CALL_PHONE`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `RECORD_AUDIO`, and Android 13+ (`TIRAMISU`) `POST_NOTIFICATIONS`.
- **Boundary Invariants:**
  - Independent leaf module with zero internal `:core:*` or `:feature:*` project dependencies.
  - Never holds `Activity` references or prompts UI dialogs directly; uses `applicationContext` safely.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `ContactPermissions` | Runtime permission reader (`currentState()`, `canRecordAudio()`, etc.) | [ContactPermissions.kt](src/main/java/com/example/contactexplorer/permissions/ContactPermissions.kt) |
| `ContactPermissionState` | Immutable snapshot of granted contact, calling, and audio flags | [ContactPermissions.kt](src/main/java/com/example/contactexplorer/permissions/ContactPermissions.kt) |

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
    :core:permissions[permissions]:::android-library
  end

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
./gradlew :core:permissions:lintDebug :core:permissions:compileDebugKotlin :core:permissions:graphCheck
```
