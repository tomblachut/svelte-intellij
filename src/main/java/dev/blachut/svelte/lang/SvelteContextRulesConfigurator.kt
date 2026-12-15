// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package dev.blachut.svelte.lang

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.polySymbols.context.PolyContextRulesProvider
import com.intellij.polySymbols.framework.PolySymbolFramework.Companion.KIND_FRAMEWORK
import com.intellij.polySymbols.query.PolySymbolQueryConfigurator

/**
 * Gives the context rules of the Svelte framework.
 */
internal class SvelteContextRulesConfigurator : PolySymbolQueryConfigurator {
  override fun getContextRulesProviders(project: Project, dir: VirtualFile): List<PolyContextRulesProvider> =
    listOf(SVELTE_CONTEXT_RULES)
}

private val SVELTE_CONTEXT_RULES: PolyContextRulesProvider = PolyContextRulesProvider.create {
  contextKind(KIND_FRAMEWORK) {
    contextName(SVELTE_FRAMEWORK_ID) {
      enabledWhen {
        pkgManagerDependencies("node-packages", listOf("svelte"))
        ideLibraries(listOf("svelte"))
      }
    }
  }
}
