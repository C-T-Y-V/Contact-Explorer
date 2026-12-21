# `:core:database`

**Layer:** Local Persistent Vault (`android-library`, Room + KSP)  
**Package:** `com.example.contactexplorer.data`

## Responsibility & Boundary Contract
- **Owns:**
  - `ExplorerDatabase` (Room `version = 7`, `exportSchema = true`, stored as `contact-explorer.db`) and explicit SQLite migrations (`1 -> 7`).
  - `ExplorerDao` and all 13 persisted Room entities covering groups, memberships, favorites, recents, tags, tag assignments, 30-day recycle bin (`DeletedContact`), contact timeline (`ContactEvent`), `SmartGroupRule`, `BlockedNumber`, `CallNote`, `CallRecording`, and `CallReminder`.
- **Boundary Invariants:**
  - Must preserve schema exports under `schemas/` whenever entity schemas or DB version change.
  - Never depends on `:feature:*` or `:app`.
  - *(Architectural note: `build.gradle.kts` currently declares `api(project(":core:api"))` although `ExplorerDatabase.kt` references zero `:core:api` symbols; safe candidate for cleanup.)*

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `ExplorerDatabase` | Singleton Room database & schema migrations (`1..7`) | [ExplorerDatabase.kt](src/main/java/com/example/contactexplorer/data/ExplorerDatabase.kt) |
| `ExplorerDao` | Coroutine/Flow DAO for groups, vault, calling & timeline data | [ExplorerDatabase.kt](src/main/java/com/example/contactexplorer/data/ExplorerDatabase.kt) |
| Room Entities (`13`) | `ContactGroup`, `DeletedContact`, `CallRecording`, `BlockedNumber`, `CallNote`, `CallReminder`, etc. | [ExplorerDatabase.kt](src/main/java/com/example/contactexplorer/data/ExplorerDatabase.kt) |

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
    :core:database[database]:::android-library
  end

  :core:database --> :core:api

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
./gradlew :core:database:lintDebug :core:database:compileDebugKotlin :core:database:graphCheck
```
