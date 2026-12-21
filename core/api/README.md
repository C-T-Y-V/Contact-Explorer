# `:core:api`

**Layer:** Domain Contracts & Shared Models (`android-library` leaf module)  
**Package:** `com.example.contactexplorer` / `com.example.contactexplorer.data`

## Responsibility & Boundary Contract
- **Owns:**
  - Immutable domain value models: `Contact`, `ContactDraft`, and `LabeledValue`.
  - Search contract (`SearchEngine`, `SearchRequest`) implemented by `:feature:search`.
  - Shared UI configuration enums: `ThemeMode` (8 presets), `ThemePreset`, and `FilterMode` (`ALL`, `FAVORITES`, `RECENT`, `GROUPS`, `KEYPAD`, `TOOLS`).
- **Boundary Invariants:**
  - Root leaf contract module: depends on **no** other project modules (`:core:*`, `:feature:*`, `:app`).
  - Zero Android framework dependencies inside Kotlin source files so downstream JVM unit tests run without Robolectric or emulator overhead.

## Key Public Contracts
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `Contact`, `ContactDraft`, `LabeledValue` | Core address-book & draft transfer entities | [Contact.kt](src/main/java/com/example/contactexplorer/data/Contact.kt) |
| `SearchEngine`, `SearchRequest` | Decoupled search service interface & query payload | [SearchEngine.kt](src/main/java/com/example/contactexplorer/data/SearchEngine.kt) |
| `ThemeMode`, `ThemePreset`, `FilterMode` | Heritage theme catalog (8 presets) & navigation filter modes | [ThemeMode.kt](src/main/java/com/example/contactexplorer/ThemeMode.kt) |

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
./gradlew :core:api:lintDebug :core:api:compileDebugKotlin :core:api:graphCheck
```
