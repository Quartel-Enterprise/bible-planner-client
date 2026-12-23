package com.bibleplanner.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/*
 * Why: assertModuleGraph sees only the modules a build script names. This walks the resolved classpath, so an SDK
 * or a module that arrives through another module fails the build too, with the path that brought it.
 */
@DisableCachingByDefault(because = "It only reads the resolved graph")
abstract class CheckForbiddenDependenciesTask : DefaultTask() {
    @get:Input
    abstract val rootComponent: Property<ResolvedComponentResult>

    // Prefixes of "group:name:version" for a library and of ":path:" for a module of this build.
    @get:Input
    abstract val forbiddenPrefixes: SetProperty<String>

    @TaskAction
    fun check() {
        val pathById = findShortestPaths(rootComponent.get())
        val prefixes = forbiddenPrefixes.get()
        val forbidden = pathById.filterKeys { id -> prefixes.any { prefix -> id.startsWith(prefix) } }
        if (forbidden.isNotEmpty()) {
            val details = forbidden.values.joinToString(separator = "\n") { path -> "  ${path.joinToString(" -> ")}" }
            throw GradleException("These must not reach this app:\n$details")
        }
    }

    private fun findShortestPaths(root: ResolvedComponentResult): Map<String, List<String>> {
        val pathById = mutableMapOf(root.toPathId() to listOf(root.toPathId()))
        val pending = ArrayDeque(listOf(root))
        while (pending.isNotEmpty()) {
            val component = pending.removeFirst()
            val path = pathById.getValue(component.toPathId())
            component.dependencies
                .filterIsInstance<ResolvedDependencyResult>()
                .map { dependency -> dependency.selected }
                .filter { selected -> selected.toPathId() !in pathById }
                .forEach { selected ->
                    pathById[selected.toPathId()] = path + selected.toPathId()
                    pending.addLast(selected)
                }
        }
        return pathById
    }

    private fun ResolvedComponentResult.toPathId(): String {
        val componentId = id
        return if (componentId is ProjectComponentIdentifier) {
            "${componentId.projectPath}:"
        } else {
            componentId.displayName
        }
    }
}
