# `:feature:appearance`

**Layer:** Isolated Feature (`android-feature`)  
**Package:** `com.example.contactexplorer.feature.appearance` / `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - Design system tokens (`ExplorerSemanticColors`, `ExplorerTypography`, `ExplorerShapes`, `LocalExplorerSemanticColors`, `MaterialTheme.explorerColors`, `avatarColorsFor`).
  - 8 Material 3 color schemes led by **Royal Haveli** (`RoyalHaveliColorScheme`, default dark) and **Marble Courtyard** (`MarbleCourtyardColorScheme`, light), plus Obsidian Neon, Pitch Black, Midnight Emerald, Solar Amber, Cyber Violet, and Clean Light.
  - Persistent `SharedPreferences` theme store (`ThemePreferences`) and `AppearancePlugin` toolbar switcher.
- **Boundary Invariants:**
  - Exposes Compose theme surface (`ContactExplorerTheme`, `ThemeEngine`) without depending on `:core:database`, `:core:contacts`, or other `:feature:*` modules.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `ThemeEngine`, `ContactExplorerTheme` | 8 Material 3 palettes, typography, shapes & semantic colors | [ThemeEngine.kt](src/main/java/com/example/contactexplorer/feature/appearance/ThemeEngine.kt) |
| `ThemePreferences` | `StateFlow<ThemeMode>` persistence & theme cycling | [ThemePreferences.kt](src/main/java/com/example/contactexplorer/feature/appearance/ThemePreferences.kt) |
| `AppearancePlugin` | Toolbar theme cycler plugin (`id = "appearance"`) | [AppearancePlugin.kt](src/main/java/com/example/contactexplorer/plugins/AppearancePlugin.kt) |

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
    :feature:appearance[appearance]:::android-feature
  end
  subgraph :core
    direction TB
    :core:api[api]:::android-library
    :core:plugin-api[plugin-api]:::android-library
    :core:plugin-registry[plugin-registry]:::android-library
  end

  :core:plugin-api --> :core:api
  :core:plugin-registry --> :core:plugin-api
  :feature:appearance --> :core:api
  :feature:appearance --> :core:plugin-registry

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
./gradlew :feature:appearance:lintDebug :feature:appearance:compileDebugKotlin :feature:appearance:graphCheck
```
