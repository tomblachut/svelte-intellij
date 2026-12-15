// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package dev.blachut.svelte.lang

import com.intellij.lang.javascript.frameworks.JSXmlAttributePathUtil.LEAF_FILES_KIND
import com.intellij.lang.javascript.frameworks.JSXmlAttributePathUtil.ROOT_DIRECTORIES_KIND
import com.intellij.polySymbols.framework.framework
import com.intellij.polySymbols.query.PolySymbolQueryScopeContributor
import com.intellij.polySymbols.query.PolySymbolQueryScopeProviderRegistrar
import com.intellij.polySymbols.query.PolySymbolScope
import com.intellij.polySymbols.query.polySymbolScope

/**
 * Contributes the route directory and the route leaf files of SvelteKit.
 * They are available in a Svelte project and in a project without a framework.
 */
internal class SvelteKitRoutesScopeContributor : PolySymbolQueryScopeContributor {
  override fun registerProviders(registrar: PolySymbolQueryScopeProviderRegistrar) {
    registrar
      .forAnywhere()
      .inContext { it.framework == null || it.framework == SVELTE_FRAMEWORK_ID }
      .contributeScopeProvider { _, _ -> SVELTE_KIT_ROUTES }
  }
}

private val SVELTE_KIT_ROUTES: List<PolySymbolScope> = listOf(polySymbolScope {
  provides(ROOT_DIRECTORIES_KIND, LEAF_FILES_KIND)
  requiresResolve(false)
  initialize {
    addSymbol(ROOT_DIRECTORIES_KIND, "routes")
    addSymbol(LEAF_FILES_KIND, "+page")
    addSymbol(LEAF_FILES_KIND, "+page.server")
  }
})
