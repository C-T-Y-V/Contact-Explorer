/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity.NONE
import org.gradle.api.tasks.TaskAction
import kotlin.text.RegexOption.DOT_MATCHES_ALL

/**
 * Automated module dependency graph engine modeled on Google's `android/nowinandroid` Graph tasks.
 *
 * Exposes three tasks per Gradle module (having a `build.gradle.kts`):
 * - `graphDump`: Emits deterministic Mermaid + legend definitions under `build/mermaid/`.
 * - `graphUpdate`: Synchronizes `<!--region graph-->...<!--endregion-->` inside each module's `README.md`.
 * - `graphCheck`: CI/pre-push drift gate failing if any module `README.md` graph is out of sync.
 */

private enum class GraphNodeType(val ref: String, val style: String) {
    AndroidApplication(
        ref = "android-application",
        style = "fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000",
    ),
    AndroidFeature(
        ref = "android-feature",
        style = "fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000",
    ),
    AndroidLibrary(
        ref = "android-library",
        style = "fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000",
    ),
    JvmLibrary(
        ref = "jvm-library",
        style = "fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000",
    ),
    Unknown(
        ref = "unknown",
        style = "fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000",
    ),
}

private data class ModuleEdge(
    val source: String,
    val configuration: String,
    val target: String,
) : java.io.Serializable

private class ModuleGraphCollector(
    private val supportedConfigurations: Set<String> = setOf("api", "implementation"),
) {
    private val edgesByProject = linkedMapOf<String, MutableSet<Pair<String, String>>>()
    private val nodeTypes = linkedMapOf<String, String>()
    private val visited = mutableSetOf<String>()

    fun collect(project: Project) {
        if (!visited.add(project.path)) return

        nodeTypes.putIfAbsent(project.path, classify(project).ref)
        val outgoing = edgesByProject.getOrPut(project.path) { linkedSetOf() }

        project.configurations
            .matching { it.name in supportedConfigurations }
            .forEach { config ->
                config.dependencies
                    .withType(ProjectDependency::class.java)
                    .forEach { dep ->
                        val targetProject = project.rootProject.project(dep.path)
                        outgoing += (config.name to targetProject.path)
                        collect(targetProject)
                    }
            }
    }

    fun snapshotEdges(): Map<String, Set<String>> =
        edgesByProject.mapValues { (_, pairs) ->
            pairs.mapTo(linkedSetOf()) { (cfg, target) -> "$cfg|$target" }
        }

    fun snapshotTypes(): Map<String, String> = nodeTypes.toMap()

    private fun classify(project: Project): GraphNodeType = when {
        project.pluginManager.hasPlugin("com.android.application") -> GraphNodeType.AndroidApplication
        project.pluginManager.hasPlugin("com.android.library") &&
            project.path.startsWith(":feature:") -> GraphNodeType.AndroidFeature
        project.pluginManager.hasPlugin("com.android.library") -> GraphNodeType.AndroidLibrary
        project.pluginManager.hasPlugin("org.jetbrains.kotlin.jvm") ||
            project.pluginManager.hasPlugin("java-library") -> GraphNodeType.JvmLibrary
        else -> GraphNodeType.Unknown
    }
}

@CacheableTask
abstract class ModuleGraphDumpTask : DefaultTask() {

    @get:Input
    abstract val projectPath: Property<String>

    @get:Input
    abstract val dependencies: MapProperty<String, Set<String>>

    @get:Input
    abstract val nodeTypes: MapProperty<String, String>

    @get:OutputFile
    abstract val graphFile: RegularFileProperty

    @get:OutputFile
    abstract val legendFile: RegularFileProperty

    @TaskAction
    fun generate() {
        graphFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(renderMermaid(), Charsets.UTF_8)
        }
        legendFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(renderLegend(), Charsets.UTF_8)
        }
    }

    private fun renderMermaid(): String {
        val rawEdges = dependencies.get()
        val typeMap = nodeTypes.get()

        val edges = rawEdges
            .flatMapTo(linkedSetOf()) { (source, targets) ->
                targets.map { encoded ->
                    val splitAt = encoded.indexOf('|')
                    ModuleEdge(
                        source = source,
                        configuration = encoded.substring(0, splitAt),
                        target = encoded.substring(splitAt + 1),
                    )
                }
            }

        val allNodes = edges
            .flatMap { listOf(it.source, it.target) }
            .toSet()
            .plus(projectPath.get())

        val (rootNodes, groupedNodes) = allNodes
            .groupBy { it.substringBeforeLast(":") }
            .entries
            .partition { it.key.isEmpty() }

        val lines = mutableListOf<String>()
        lines += "---"
        lines += "config:"
        lines += "  layout: elk"
        lines += "  elk:"
        lines += "    nodePlacementStrategy: SIMPLE"
        lines += "---"
        lines += "graph TB"

        val orderedGroups = groupedNodes
            .sortedWith(
                compareBy(
                    { (group, _) ->
                        edges.count { edge ->
                            val targetGroup = edge.target.substringBeforeLast(":")
                            targetGroup == group && edge.source.substringBeforeLast(":") != group
                        }
                    },
                    { -it.value.size },
                    { it.key },
                ),
            )

        orderedGroups.forEach { (group, projects) ->
            lines += "  subgraph $group"
            lines += "    direction TB"
            projects.sorted().forEach { path ->
                val ref = typeMap[path] ?: GraphNodeType.Unknown.ref
                lines += "    $path[${path.substringAfterLast(":")}]:::$ref"
            }
            lines += "  end"
        }

        rootNodes
            .flatMap { it.value }
            .sortedDescending()
            .forEach { path ->
                val ref = typeMap[path] ?: GraphNodeType.Unknown.ref
                lines += "  $path[${path.substringAfterLast(":")}]:::$ref"
            }

        if (edges.isNotEmpty()) {
            lines += ""
            edges
                .sortedWith(compareBy({ it.source }, { it.target }, { it.configuration }))
                .forEach { edge ->
                    val arrow = when (edge.configuration) {
                        "api" -> "-->"
                        "implementation" -> "-.->"
                        else -> "-.->|${edge.configuration}|"
                    }
                    lines += "  ${edge.source} $arrow ${edge.target}"
                }
        }

        lines += ""
        GraphNodeType.entries.forEach { type ->
            lines += "classDef ${type.ref} ${type.style};"
        }

        return lines.joinToString("\n")
    }

    private fun renderLegend(): String {
        val lines = mutableListOf(
            "graph TB",
            "  application[application]:::${GraphNodeType.AndroidApplication.ref}",
            "  feature[feature]:::${GraphNodeType.AndroidFeature.ref}",
            "  library[library]:::${GraphNodeType.AndroidLibrary.ref}",
            "  jvm[jvm]:::${GraphNodeType.JvmLibrary.ref}",
            "",
            "  application -. implementation .-> feature",
            "  library -- api --> jvm",
            "",
        )
        GraphNodeType.entries.forEach { type ->
            lines += "classDef ${type.ref} ${type.style};"
        }
        return lines.joinToString("\n")
    }
}

private object ModuleGraphSupport {
    fun formatRegion(mermaid: String, legend: String): String =
        listOf(
            "<!--region graph-->",
            "```mermaid",
            mermaid.trimEnd(),
            "```",
            "",
            "<details><summary>Graph legend</summary>",
            "",
            "```mermaid",
            legend.trimEnd(),
            "```",
            "",
            "</details>",
            "<!--endregion-->",
        ).joinToString("\n")
}

abstract class ModuleGraphUpdateTask : DefaultTask() {

    @get:Input
    abstract val projectPath: Property<String>

    @get:InputFile
    @get:PathSensitive(NONE)
    abstract val graphFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(NONE)
    abstract val legendFile: RegularFileProperty

    @get:OutputFile
    abstract val readmeFile: RegularFileProperty

    @TaskAction
    fun updateReadme() {
        val file = readmeFile.get().asFile
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText(
                listOf(
                    "# `${projectPath.get()}`",
                    "",
                    "## Module dependency graph",
                    "",
                    "<!--region graph--><!--endregion-->",
                    "",
                ).joinToString("\n"),
                Charsets.UTF_8,
            )
        }

        val regionRegex = """<!--region graph-->.*?<!--endregion-->""".toRegex(DOT_MATCHES_ALL)
        val existing = file.readText(Charsets.UTF_8).replace("\r\n", "\n")
        if (!regionRegex.containsMatchIn(existing)) {
            throw GradleException(
                "Missing <!--region graph-->...<!--endregion--> markers in ${file.absolutePath}",
            )
        }

        val replacement = ModuleGraphSupport.formatRegion(
            mermaid = graphFile.get().asFile.readText(Charsets.UTF_8).replace("\r\n", "\n"),
            legend = legendFile.get().asFile.readText(Charsets.UTF_8).replace("\r\n", "\n"),
        )
        val updated = existing.replace(regionRegex) { replacement }
        file.writeText(updated, Charsets.UTF_8)
    }
}

abstract class ModuleGraphCheckTask : DefaultTask() {

    @get:Input
    abstract val projectPath: Property<String>

    @get:InputFile
    @get:PathSensitive(NONE)
    abstract val graphFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(NONE)
    abstract val legendFile: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(NONE)
    abstract val readmeFile: RegularFileProperty

    @TaskAction
    fun verify() {
        val file = readmeFile.orNull?.asFile
        if (file == null || !file.exists()) {
            throw GradleException(
                "[${projectPath.get()}] Missing README.md for module ${projectPath.get()}. Run './gradlew graphUpdate' to bootstrap it.",
            )
        }
        val existing = file.readText(Charsets.UTF_8).replace("\r\n", "\n")
        val regionRegex = """<!--region graph-->.*?<!--endregion-->""".toRegex(DOT_MATCHES_ALL)
        val match = regionRegex.find(existing)
            ?: throw GradleException(
                "[${projectPath.get()}] README.md is missing <!--region graph-->...<!--endregion--> markers (${file.name}).",
            )

        val expected = ModuleGraphSupport.formatRegion(
            mermaid = graphFile.get().asFile.readText(Charsets.UTF_8).replace("\r\n", "\n"),
            legend = legendFile.get().asFile.readText(Charsets.UTF_8).replace("\r\n", "\n"),
        )

        if (match.value != expected) {
            throw GradleException(
                "[${projectPath.get()}] Module dependency graph in ${projectPath.get()}/README.md is out of sync with build.gradle.kts. Run './gradlew graphUpdate' to update it.",
            )
        }
    }
}

subprojects {
    val subproject = this
    if (!subproject.buildFile.exists()) return@subprojects

    val dumpTask = subproject.tasks.register("graphDump", ModuleGraphDumpTask::class.java) {
        group = "documentation"
        description = "Dumps live Gradle project dependencies for ${subproject.path} as Mermaid."

        val collector = ModuleGraphCollector().apply { collect(subproject) }
        projectPath.set(subproject.path)
        dependencies.set(collector.snapshotEdges())
        nodeTypes.set(collector.snapshotTypes())
        graphFile.set(subproject.layout.buildDirectory.file("mermaid/graph.txt"))
        legendFile.set(subproject.layout.buildDirectory.file("mermaid/legend.txt"))
    }

    val updateTask = subproject.tasks.register("graphUpdate", ModuleGraphUpdateTask::class.java) {
        group = "documentation"
        description = "Updates <!--region graph--> inside ${subproject.path}/README.md."
        projectPath.set(subproject.path)
        graphFile.set(dumpTask.flatMap { it.graphFile })
        legendFile.set(dumpTask.flatMap { it.legendFile })
        readmeFile.set(subproject.layout.projectDirectory.file("README.md"))
    }

    subproject.tasks.register("graphCheck", ModuleGraphCheckTask::class.java) {
        group = "verification"
        description = "Verifies ${subproject.path}/README.md graph matches live Gradle dependencies."
        mustRunAfter(updateTask)
        projectPath.set(subproject.path)
        graphFile.set(dumpTask.flatMap { it.graphFile })
        legendFile.set(dumpTask.flatMap { it.legendFile })
        readmeFile.set(subproject.layout.projectDirectory.file("README.md"))
    }
}
