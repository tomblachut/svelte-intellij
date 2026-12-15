// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package dev.blachut.svelte.lang.service

import com.intellij.javascript.nodejs.execution.eel.NodeEelRun
import com.intellij.lang.typescript.lsp.JSFrameworkLsp4jServer
import com.intellij.lang.typescript.lsp.JSFrameworkLspClientDescriptor
import com.intellij.lang.typescript.lsp.JSFrameworkLspIntegrationProvider
import com.intellij.lang.typescript.lsp.JSLspClientWidgetItem
import com.intellij.lang.typescript.lsp.getTypeScriptServiceDirectory
import com.intellij.openapi.application.runReadActionBlocking
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.io.NioFiles
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.eel.path.EelPath
import com.intellij.platform.lsp.api.LspClient
import com.intellij.platform.lsp.api.lsWidget.LspClientWidgetItem
import dev.blachut.svelte.lang.service.settings.SvelteServiceConfigurable
import icons.SvelteIcons
import org.eclipse.lsp4j.jsonrpc.services.JsonNotification
import org.eclipse.lsp4j.services.LanguageServer

/**
 * @see SvelteLspTypeScriptService
 */
internal class SvelteLspIntegrationProvider : JSFrameworkLspIntegrationProvider(SvelteLspServerActivationRule) {
  override fun createLspServerDescriptor(project: Project): JSFrameworkLspClientDescriptor = SvelteLspClientDescriptor(project)

  override fun createWidgetItem(lspClient: LspClient, currentFile: VirtualFile?): LspClientWidgetItem =
    JSLspClientWidgetItem(lspClient, currentFile, SvelteIcons.Original, SvelteIcons.Desaturated, SvelteServiceConfigurable::class.java)
}

/**
 * @see SvelteLspTypeScriptService
 */
internal class SvelteLspClientDescriptor(project: Project) :
  JSFrameworkLspClientDescriptor(project, SvelteLspServerActivationRule, "Svelte") {
  override val lsp4jServerClass: Class<out LanguageServer> = SvelteLsp4jServer::class.java

  override fun getDiagnosticsConfiguration(lspClient: LspClient): DiagnosticsConfiguration {
    // Svelte can advertise diagnosticProvider even when it selected publish mode from client capabilities.
    val serverSupportsPullDiagnostics = lspClient.initializeResult?.capabilities?.diagnosticProvider != null
    val clientRequestedPullDiagnostics = clientCapabilities.textDocument?.diagnostic != null
    return if (serverSupportsPullDiagnostics && clientRequestedPullDiagnostics) PullDiagnostics else PublishDiagnostics(1)
  }

  override fun getNodePathsForLspServer(eelRun: NodeEelRun): List<EelPath> {
    if (!isBundledSvelteLspServerSelected(project)) return emptyList()

    // A Yarn Plug'n'Play reference, such as `yarn:package.json:typescript`, is no directory.
    val tsPath = NioFiles.toPath(runReadActionBlocking { getTypeScriptServiceDirectory(project) })
    if (tsPath == null || !tsPath.isAbsolute) return emptyList()
    return listOf(eelRun.toTargetPathOrUpload(tsPath))
  }
}

internal interface SvelteLsp4jServer : JSFrameworkLsp4jServer {
  @JsonNotification("\$/onDidChangeTsOrJsFile")
  fun didChangeTsOrJsFile(params: SvelteLspDidChangeTsOrJsFileParams)
}
