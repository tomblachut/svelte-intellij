package dev.blachut.svelte.lang

import com.intellij.codeInspection.InspectionProfileEntry
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.javascript.web.hasFilesOfType
import com.intellij.lang.PsiBuilder
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.polySymbols.context.PolyContext
import com.intellij.polySymbols.framework.PolySymbolFramework.Companion.KIND_FRAMEWORK
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.xml.XmlTag
import com.intellij.xml.util.HtmlUtil
import dev.blachut.svelte.lang.psi.SvelteHtmlFile

fun isSvelteContext(context: PsiElement): Boolean {
  return context.containingFile is SvelteHtmlFile
}

fun isSvelteContext(file: VirtualFile): Boolean {
  return file.fileType == SvelteHtmlFileType
}

/** The name of the Svelte framework in the [KIND_FRAMEWORK] context. */
const val SVELTE_FRAMEWORK_ID: String = "svelte"

fun isSvelteProjectContext(context: PsiElement): Boolean {
  return PolyContext.get(KIND_FRAMEWORK, context) == SVELTE_FRAMEWORK_ID
}

fun isSvelteProjectContext(project: Project, context: VirtualFile): Boolean {
  return PolyContext.get(KIND_FRAMEWORK, context, project) == SVELTE_FRAMEWORK_ID
}

fun isSvelteComponentTag(tagName: CharSequence): Boolean {
  return tagName.isNotEmpty() && tagName[0].isUpperCase()
}

fun isSvelteNamespacedComponentTag(tagName: CharSequence): Boolean {
  return tagName.contains('.')
}

fun isTSLangValue(value: String?): Boolean {
  return value == "ts" || value == "typescript"
}

fun PsiBuilder.isTokenAfterWhiteSpace(): Boolean {
  // tokenType is called because it skips whitespaces, unlike bare advanceLexer()
  this.tokenType
  val lastRawToken = this.rawLookup(-1)
  return lastRawToken === TokenType.WHITE_SPACE
}

fun XmlTag.isScriptOrStyleTag(): Boolean {
  return this.name == HtmlUtil.SCRIPT_TAG_NAME || this.name == HtmlUtil.STYLE_TAG_NAME
}

internal inline fun <reified T : LocalInspectionTool> String.equalsName(): Boolean {
  return this == InspectionProfileEntry.getShortName(T::class.java.simpleName)
}

fun hasSvelteFiles(project: Project): Boolean {
  return hasFilesOfType(project, SvelteHtmlFileType)
}