package dev.blachut.svelte.lang.codeInsight

import com.intellij.codeInsight.editorActions.XmlTagNameSynchronizer
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.idea.IJIgnore
import com.intellij.testFramework.junit5.TestApplication
import com.intellij.testFramework.runInEdtAndWait
import dev.blachut.svelte.lang.SvelteTestScenario
import dev.blachut.svelte.lang.SvelteTestScriptLang
import dev.blachut.svelte.lang.configureBundledSvelte
import dev.blachut.svelte.lang.svelteCodeInsightFixture
import dev.blachut.svelte.lang.svelteProjectFixture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@TestApplication
class SvelteCompletionTest {
  private val projectFixture = svelteProjectFixture()
  private val myFixture by svelteCodeInsightFixture(projectFixture)

  private val props = "\$props" // to trick Kotlin

  @Test
  fun testScriptKeywordsJS() {
    myFixture.configureByText("Component.svelte", "<script><caret></script>")
    val items = myFixture.completeBasic()
    hasElements(items, "export")
    noElements(items, "interface")
  }

  @Test
  fun testScriptKeywordsTS() {
    myFixture.configureByText("Component.svelte", """<script lang="ts"><caret></script>""")
    hasElements(myFixture.completeBasic(), "export", "interface")
  }

  @Test
  fun testContextModuleAttribute() {
    myFixture.configureByText("foo.svelte", "<script c<caret>></script>")
    hasElements(myFixture.completeBasic(), """context="module"""")
  }

  @Test
  fun testExistContextAttribute() {
    myFixture.configureByText("foo.svelte", """<script context="module" c<caret>></script>""")
    noElements(myFixture.completeBasic(), """context="module"""")
  }

  @Test
  fun testGenericsAttribute() {
    myFixture.configureByText("foo.svelte", "<script g<caret>></script>")
    hasElements(myFixture.completeBasic(), """generics="T"""")
  }

  @Test
  fun testExistGenericsAttribute() {
    myFixture.configureByText("foo.svelte", """<script generics="T" g<caret>></script>""")
    noElements(myFixture.completeBasic(), """generics="T"""")
  }

  /**
   * Imports are hoisted above the generated `render()` function by svelte2tsx and so are usable in
   * a generics constraint; a type declared in the `<script>` body stays inside `render()` and is
   * not ("Base is not defined"), so it must not be offered here either.
   */
  @Test
  fun testGenericsConstraintCompletesImportedTypesOnly() {
    myFixture.addFileToProject("types.ts", "export interface Imported { name: string }")
    myFixture.configureByText("foo.svelte", """
      <script lang="ts" generics="T extends <caret>">
        import type { Imported } from './types';
        interface Local { id: number }
        export let item: T;
      </script>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "Imported")
    noElements(items, "Local")
  }

  @Test
  fun testStyleLang() {
    myFixture.configureByText("foo.svelte", """<style lang="<caret>"></style>""")
    hasElements(myFixture.completeBasic(), "css")
  }

  @Test
  fun testSimpleTagAttribute() {
    myFixture.configureByText("foo.svelte", "<div c<caret>></div>")
    noElements(myFixture.completeBasic(), """context="module"""")
  }

  @Test
  fun testSimpleTag() {
    myFixture.configureByText("Hello.svelte", "<h1>Test</h1>")
    myFixture.configureByText("foo.svelte", "<<caret>")
    hasElements(myFixture.completeBasic(), "div", "main", "svelte:body", "svelte:self", "svelte:element")
  }

  @Test
  fun testSimpleTagNested() {
    myFixture.configureByText("Hello.svelte", "<h1>Test</h1>")
    myFixture.configureByText("foo.svelte", "<div><<caret></div>")
    hasElements(myFixture.completeBasic(), "div", "svelte:body", "svelte:self", "svelte:element")
  }

  @Test
  fun testSimpleSvelteNamespace() {
    myFixture.configureByText("Hello.svelte", "<h1>Test</h1>")
    myFixture.configureByText("foo.svelte", "<svelte:<caret>")
    hasElements(myFixture.completeBasic(), "body", "self", "element")
  }

  @Test
  fun testComponentImportNoScript() {
    myFixture.configureByText("Hello.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Usage.svelte", """
      <h1><Hel<caret></h1>
    """.trimIndent())
    myFixture.completeBasic()
    myFixture.checkResult("""
      <script>
          import Hello from "./Hello.svelte";
      </script>

      <h1><Hello</h1>
    """.trimIndent())
  }

  @Test
  fun testComponentImportWithScript() {
    myFixture.configureByText("Hello.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Usage.svelte", """
      <h1><Hel<caret></h1>
      <script>
        console.log("hello")
      </script>
    """.trimIndent())
    myFixture.completeBasic()
    myFixture.checkResult("""
      <h1><Hello</h1>
      <script>
        import Hello from "./Hello.svelte";

        console.log("hello")
      </script>
    """.trimIndent())
  }

  @Test
  fun testComponentImportSyncTagEditing() {
    myFixture.configureByText("Hello.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Usage.svelte", """
      <h1><Hel<caret>></Hel></h1>
    """.trimIndent())
    runInEdtAndWait { XmlTagNameSynchronizer.getInstance(myFixture.project).waitForSynchronizersCreation() }
    myFixture.completeBasic()
    myFixture.checkResult("""
      <script>
          import Hello from "./Hello.svelte";
      </script>

      <h1><Hello></Hello></h1>
    """.trimIndent())
  }

  @Test
  fun testComponentsTopLevel() {
    myFixture.configureByText("Hello1.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Hello2.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Usage.svelte", "<Hel<caret>")
    hasElements(myFixture.completeBasic(), "Hello1", "Hello2")
  }

  @Test
  fun testComponentCaseSensitivity() {
    myFixture.configureByText("Hello1.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Hello2.svelte", "<h1>Test</h1>")
    myFixture.configureByText("Usage.svelte", "<hel<caret>")
    hasElements(myFixture.completeBasic(), "Hello1", "Hello2")
  }

  @Test
  @IJIgnore(issue = "AT-4013")
  fun testComponentImportVariants() {
    myFixture.addFileToProject("Hello1.svelte", "<h1>Test</h1>")
    myFixture.addFileToProject("lib.ts", """
      class SvelteComponent {} // Svelte 4+
      class Intermediate extends SvelteComponent {}
      class SvelteComponentTyped {} // Svelte 3
      
      export default class Hello3 extends SvelteComponent {}
      export class Hello4 extends SvelteComponent {}
      export class Hello5 extends Intermediate {}
      export class Hello6 extends SvelteComponentTyped {}
      export class HelloInvalid {}
    """.trimIndent())
    myFixture.configureByText("Usage.svelte", """
      <<caret>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "Hello1", "Hello3", "Hello4", "Hello5", "Hello6")
    noElements(items, "HelloInvalid", "SvelteComponent", "SvelteComponentTyped")
  }

  @Test
  fun testAfterDollarJS(): Unit = storeAfterDollar.perform(SvelteTestScriptLang.JS)

  @Test
  fun testAfterDollarTS(): Unit = storeAfterDollar.perform(SvelteTestScriptLang.TS)

  private val storeAfterDollar = SvelteTestScenario { langExt, _ ->
    myFixture.configureBundledSvelte()
    myFixture.configureByText("stores.$langExt", """
      import { writable } from "svelte/store";
      export const count = writable(5);
    """.trimIndent())
    val count = "\$count" // to trick Kotlin
    myFixture.configureByText("Foo.svelte", """
      <script lang="$langExt">
        import { count } from "./stores";
      </script>

      <section>{$<caret>}</section>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "count")
    @Suppress("RemoveSingleExpressionStringTemplate")
    noElements(items, "$count")
  }

  @Test
  fun testWithoutDollarJS(): Unit = storeWithoutDollar.perform(SvelteTestScriptLang.JS)

  @Test
  fun testWithoutDollarTS(): Unit = storeWithoutDollar.perform(SvelteTestScriptLang.TS)

  private val storeWithoutDollar = SvelteTestScenario { langExt, _ ->
    myFixture.configureBundledSvelte()
    myFixture.configureByText("stores.$langExt", """
      import { writable } from "svelte/store";
      export const count = writable(5);
    """.trimIndent())
    val count = "\$count" // to trick Kotlin
    myFixture.configureByText("Foo.svelte", """
      <script lang="$langExt">
        import { count } from "./stores";
      </script>

      <section>{<caret>}</section>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "count")
    @Suppress("RemoveSingleExpressionStringTemplate")
    noElements(items, "$count")
  }

  @Test
  fun testReactiveStatement() {
    myFixture.configureByText("Test.svelte", """
      <script>
        export let hello11 = "src"
        let hello11Local = "src";
        $: hello11Reactive = 20;

        $: true && hello<caret>
      </script>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "hello11", "hello11Local", "hello11Reactive")
    assertEquals(3, items.size)
  }

  @Test
  fun testInterpolation() {
    myFixture.configureByText("Test.svelte", """
      <script>
        export let hello11;
        let hello11Local = 10;
        $: hello11Reactive = 20;
      </script>
      <div>{h<caret>}</div>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "hello11", "hello11Local", "hello11Reactive")
  }

  @Test
  fun testInterpolationInAttribute() {
    myFixture.configureByText("Test.svelte", """
      <script>
        export let hello11 = "src"
        let hello11Local = "src";
        $: hello11Reactive = 20;
      </script>
      <img src={hello<caret>}>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "hello11", "hello11Local", "hello11Reactive")
    assertEquals(3, items.size)
  }

  @Test
  fun testKeywords() {
    myFixture.configureByText("Test.svelte", """
      <div>{<caret>}</div>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "#if", "#each", "#await", "#snippet", "@html", "@debug", "@render", "@const")
  }

  @Test
  fun testKeywords2() {
    myFixture.configureByText("Test.svelte", """
      <div>{#aw<caret>}</div>
    """.trimIndent())
    val items = myFixture.completeBasic()
    assertNull(items)
    myFixture.checkResult("""
      <div>{#await <caret>}</div>
    """.trimIndent())
  }

  @Test
  fun testConstTagVariables() {
    myFixture.configureByText("Test.svelte", """
      {#if true}
        {@const localOne = 3}
        {<caret>}
        {@const localTwo = 3}
      {/if}
    """.trimIndent())
    hasElements(myFixture.completeBasic(), "localOne", "localTwo")
  }

  @Test
  fun testLetTagCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            {#if true}
                {let myValue = 1}
                {my<caret>}
            {/if}
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    if (items != null) {
      hasElements(items, "myValue")
    }
    else {
      myFixture.checkResult("""
            {#if true}
                {let myValue = 1}
                {myValue<caret>}
            {/if}
            """.trimIndent())
    }
  }

  @Test
  fun testTopLevelDeclarationTagCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            {const myValue = 1}
            {my<caret>}
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    if (items != null) {
      hasElements(items, "myValue")
    }
    else {
      myFixture.checkResult("""
            {const myValue = 1}
            {myValue<caret>}
            """.trimIndent())
    }
  }

  @Test
  fun testMustache() {
    myFixture.configureByText("Hello.svelte", """
      <script></script>
      {#if <caret>}
      {/if}
    """.trimIndent())
    hasElements(myFixture.completeBasic(), "true", "false")
  }

  @Test
  fun testSnippetParameterUsage() {
    myFixture.configureByText("Hello.svelte", """
      {#snippet figure(one, two)}
        <img src={<caret>} alt="image" />
      {/snippet}
    """.trimIndent())
    hasElements(myFixture.completeBasic(), "one", "two")
  }

  @Test
  fun testSnippetRender() {
    myFixture.configureByText("Hello.svelte", """
      <script lang="ts">
        import type { Snippet } from 'svelte';
      
        let { children }: { children: Snippet } = $props();
      </script>
      
      {#snippet figure(image)}
        <img src={image.src} alt={image.caption} />
      {/snippet}
      
      <button>
        {@render <caret>}
      </button>
    """.trimIndent())
    hasElements(myFixture.completeBasic(), "children", "figure")
  }

  @Test
  fun testSnippetFromScript() {
    myFixture.configureByText("Hello.svelte", """
      <script lang="ts">
        import type { Snippet } from 'svelte';
      
        let { children }: { children: Snippet } = $props();
        
        <caret>
      </script>
      
      {#snippet figure(image)}
        <img src={image.src} alt={image.caption} />
      {/snippet}
    """.trimIndent())
    hasElements(myFixture.completeBasic(), "children", "figure")
  }

  @Test
  fun testDirectivesOnElement() {
    myFixture.configureByText("Usage.svelte", "<h1 <caret>>Test</h1>")
    val items = myFixture.completeBasic()
    hasElements(items, "bind:", "on:", "class:", "use:", "transition:", "in:", "out:", "animate:", "let:")
  }

  @Test
  fun testDirectivesOnComponent() {
    myFixture.configureByText("Usage.svelte", "<Box <caret>>Test</Box>")
    val items = myFixture.completeBasic()
    hasElements(items, "bind:", "on:", "let:")
    noElements(items, "class:", "use:", "transition:", "in:", "out:", "animate:")
  }

  @Test
  fun testBindDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        let localVariable = "localVariableValue"
      </script>
      <h1 bind:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "title")
    noElements(items, "onclick", "localVariable")
  }

  @Test
  fun testOnDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        let localVariable = "localVariableValue"
      </script>
      <h1 on:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "click")
    noElements(items, "onclick", "localVariable")
  }

  @Test
  fun testClassDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        let localVariable = "localVariableValue"
      </script>
      <h1 class:<caret>>Hello</h1>
      <style>
        .localClass {}
      </style>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "localVariable", "localClass")
  }

  @Test
  fun testUseDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        function action() {}
      </script>
      <h1 use:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "action")
  }

  @Test
  fun testTransitionDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        function fade() {}
      </script>
      <h1 transition:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "fade")
  }

  @Test
  fun testInDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        function fade() {}
      </script>
      <h1 in:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "fade")
  }

  @Test
  fun testOutDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        function fade() {}
      </script>
      <h1 out:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "fade")
  }

  @Test
  fun testAnimateDirective() {
    myFixture.configureByText("Usage.svelte", """
      <script>
        function fade() {}
      </script>
      <h1 animate:<caret>>Hello</h1>
    """.trimIndent())
    val items = myFixture.completeBasic()
    hasElements(items, "fade")
  }

  @Test
  fun testPrefetchAttribute() {
    myFixture.configureByText("Test.svelte", """
      <a svp<caret>>Hello</a>
    """.trimIndent())
    myFixture.completeBasic()
    myFixture.checkResult("""
      <a sveltekit:prefetch<caret>>Hello</a>
    """.trimIndent())
  }

  @Test
  fun testGenericType() {
    myFixture.configureByText("Test.svelte", """
      <script lang="ts" generics="Generic extends string">
        function process(item: Gene<caret>
      </script>
    """.trimIndent())
    myFixture.completeBasic()
    myFixture.type('\t')
    myFixture.checkResult("""
      <script lang="ts" generics="Generic extends string">
        function process(item: Generic
      </script>
    """.trimIndent())
  }

  // TypeScript in markup completion tests
  @Test
  fun testTsGenericCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            <script lang="ts" generics="T extends { name: string; age: number }">
                export let item: T;
            </script>

            <div>{item.<caret>}</div>
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    hasElements(items, "name", "age")
  }

  @Test
  fun testTsInterfacePropertyCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            <script lang="ts">
                interface User {
                    name: string;
                    email: string;
                    age: number;
                }
                let user: User = { name: 'Alice', email: 'alice@example.com', age: 30 };
            </script>

            <div>{user.<caret>}</div>
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    hasElements(items, "name", "email", "age")
  }

  @Test
  fun testTsEachBlockItemCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            <script lang="ts">
                interface Item {
                    id: number;
                    name: string;
                    description: string;
                }
                let items: Item[] = [{ id: 1, name: 'A', description: 'First' }];
            </script>

            {#each items as item}
                <div>{item.<caret>}</div>
            {/each}
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    hasElements(items, "id", "name", "description")
  }

  @Test
  fun testTsAwaitBlockValueCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            <script lang="ts">
                interface ApiResponse {
                    data: string;
                    status: number;
                }
                let promise: Promise<ApiResponse> = Promise.resolve({ data: 'test', status: 200 });
            </script>

            {#await promise then response}
                <div>{response.<caret>}</div>
            {/await}
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    hasElements(items, "data", "status")
  }

  @Test
  fun testTsSnippetParameterCompletion() {
    myFixture.configureByText(
      "Example.svelte", """
            <script lang="ts">
                interface User {
                    name: string;
                    email: string;
                    age: number;
                }
            </script>

            {#snippet userCard(user: User)}
                <div>{user.<caret>}</div>
            {/snippet}
            """.trimIndent()
    )
    val items = myFixture.completeBasic()
    hasElements(items, "name", "email", "age")
  }

  @Test
  fun testAttachCompletionInCurlyBraces() {
    myFixture.configureByText("Component.svelte", "<div {<caret>}></div>")
    val items = myFixture.completeBasic()
    hasElements(items, "@attach")
  }

  @Test
  fun testAttachCompletionAfterAt() {
    myFixture.configureByText("Component.svelte", "<div {@<caret>}></div>")
    val items = myFixture.completeBasic()
    hasElements(items, "@attach")
  }

  @Test
  fun testAttachCompletionWithPartialKeyword() {
    myFixture.configureByText("Component.svelte", "<div {@att<caret>}></div>")
    myFixture.completeBasic()
    myFixture.checkResult("<div {@attach <caret>}></div>")
  }

  @Test
  fun testAttachCompletionNotInScript() {
    myFixture.configureByText("Component.svelte", """
      <script>
        const x = {<caret>};
      </script>
    """.trimIndent())
    val items = myFixture.completeBasic()
    noElements(items, "@attach")
  }

  @Test
  fun testAttachCompletionNotInRegularAttribute() {
    myFixture.configureByText("Component.svelte", """<div class="<caret>"></div>""")
    val items = myFixture.completeBasic()
    noElements(items, "@attach")
  }

  @Test
  fun testAttachCompletionWithOtherAttributes() {
    myFixture.configureByText("Component.svelte", """<div class="test" {<caret>}></div>""")
    val items = myFixture.completeBasic()
    hasElements(items, "@attach")
  }

  @Test
  fun testAttachCompletionMultiple() {
    myFixture.configureByText("Component.svelte", """<div {@attach first} {<caret>}></div>""")
    val items = myFixture.completeBasic()
    hasElements(items, "@attach")
  }
  private fun checkElements(items: Array<LookupElement>, expected: Boolean, vararg variants: String) {
    val toCheck = setOf(*variants)
    val matched = mutableSetOf<String>()
    for (e in items) {
      val lookupString = e.lookupString
      if (toCheck.contains(lookupString)) {
        matched.add(lookupString)
      }
      if (matched.size == variants.size) break
    }
    if (expected) {
      assertTrue(matched.size == variants.size, "Actual: ${items.map { it.lookupString }}")
    }
    else {
      assertTrue(matched.isEmpty(), "Actual: ${items.map { it.lookupString }}")
    }
  }

  private fun hasElements(items: Array<LookupElement>, vararg variants: String) {
    checkElements(items, true, *variants)
  }

  private fun noElements(items: Array<LookupElement>, vararg variants: String) {
    checkElements(items, false, *variants)
  }
}
