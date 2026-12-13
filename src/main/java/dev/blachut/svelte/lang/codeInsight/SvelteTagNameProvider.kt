package dev.blachut.svelte.lang.codeInsight

import com.intellij.codeInsight.completion.PrioritizedLookupElement
import com.intellij.codeInsight.completion.XmlTagInsertHandler
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.psi.xml.XmlTag
import com.intellij.xml.XmlTagNameProvider
import dev.blachut.svelte.lang.psi.SvelteHtmlTag
import icons.SvelteIcons

// Vue plugin uses 100, it's ok for now
const val highPriority = 100.0
private const val mediumPriority = 50.0

// TODO Merge with createSvelteBareTagLookupElements
// TODO Use XmlTagInsertHandler
private fun createSvelteNamespaceTagLookupElements(): List<LookupElement> {
  return svelteTagNames.map {
    LookupElementBuilder.create(sveltePrefix + it).withIcon(SvelteIcons.Gray)
  }
}

private fun createSlotLookupElement(): LookupElement {
  return LookupElementBuilder.create("slot").withIcon(SvelteIcons.Gray).withInsertHandler(XmlTagInsertHandler.INSTANCE)
}

/**
 * When user auto completes after writing colon in "svelte", editor will produce i.e. "svelte:svelte:self".
 */
private fun createSvelteBareTagLookupElements(): List<LookupElement> {
  return svelteTagNames.map {
    val lookupElement = LookupElementBuilder.create(it).withIcon(SvelteIcons.Gray)
    PrioritizedLookupElement.withPriority(lookupElement, mediumPriority)
  }
}

/**
 * Feeds data for tag name completion popup, including HtmlElementInTextCompletionProvider (completion without a leading <).
 *
 * For components, see [SvelteComponentCompletionContributor] due to performance reasons.
 */
internal class SvelteTagNameProvider : XmlTagNameProvider {
  override fun addTagNameVariants(resultElements: MutableList<LookupElement>, tag: XmlTag, namespacePrefix: String) {
    if (tag !is SvelteHtmlTag) return

    if (svelteNamespace == namespacePrefix) {
      resultElements.addAll(createSvelteBareTagLookupElements())
    }
    else if (namespacePrefix.isEmpty()) {
      resultElements.addAll(createSvelteNamespaceTagLookupElements())
      resultElements.add(createSlotLookupElement())
    }
  }
}
