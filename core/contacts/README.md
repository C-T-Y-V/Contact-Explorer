# `:core:contacts`

**Layer:** Data & Portability Engine (`android-library`)  
**Package:** `com.example.contactexplorer.data`

## Responsibility & Boundary Contract
- **Owns:**
  - Android `ContactsContract` `ContentResolver` read/write adapter (`ContactsRepository`) with a 300ms debounced `ContentObserver` (`observeContactsChanges()`).
  - Offline vCard (`.vcf`), CSV (`.csv`), and standalone local device vault (`VaultData` JSON / `.cebak`) serialization & parsing (`ContactTransfer`).
- **Boundary Invariants:**
  - Depends strictly on `:core:api` (`api` because public signatures return/accept `Contact` and `ContactDraft`).
  - Never accesses Room DB (`:core:database`), feature modules, or UI components directly.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `ContactsRepository` | System `ContactsContract` CRUD & debounced Flow observer | [ContactsRepository.kt](src/main/java/com/example/contactexplorer/data/ContactsRepository.kt) |
| `ContactTransfer`, `VaultData` | RFC vCard, CSV (`toCsv`/`fromCsv`), and `.cebak` vault codec | [ContactTransfer.kt](src/main/java/com/example/contactexplorer/data/ContactTransfer.kt) |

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
    :core:contacts[contacts]:::android-library
  end

  :core:contacts --> :core:api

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
./gradlew :core:contacts:testDebugUnitTest :core:contacts:lintDebug :core:contacts:graphCheck
```
