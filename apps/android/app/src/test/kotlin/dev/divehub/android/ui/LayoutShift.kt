package dev.divehub.android.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.DpRect
import org.junit.Assert.assertEquals

/**
 * FAH-991: guards the layout-shift rule (FAH-987, Note 4). A control the user operates keeps its bounds when the
 * content it controls or the loading state changes; a skeleton row has the loaded row's height and lead-icon position.
 */
private const val ToleranceDp = 0.5f

/**
 * Reads the bounds of the node [find] returns, runs [change] (flip the state, switch the tab), waits for idle and
 * asserts the same node has the same bounds. [name] says which control moved.
 */
internal fun ComposeContentTestRule.assertBoundsKept(
    name: String,
    find: () -> SemanticsNodeInteraction,
    change: () -> Unit,
) {
    waitForIdle()
    val before = find().getBoundsInRoot()
    change()
    waitForIdle()
    assertSameBounds(name, before, find().getBoundsInRoot())
}

/**
 * Like [assertBoundsKept], for a block whose position may move because the loaded page adds a line above it (the sync
 * line over the Logbook's stats card): width and height must stay, so nothing below it jumps by the block's own size.
 */
internal fun ComposeContentTestRule.assertSizeKept(
    name: String,
    find: () -> SemanticsNodeInteraction,
    change: () -> Unit,
) {
    waitForIdle()
    val before = find().getBoundsInRoot()
    change()
    waitForIdle()
    val after = find().getBoundsInRoot()
    assertEquals("$name width", before.width(), after.width(), ToleranceDp)
    assertEquals("$name height", before.height(), after.height(), ToleranceDp)
}

/**
 * Reads the bounds of the first [count] nodes [find] returns, runs [change], then asserts the first [count] nodes
 * [findAfter] returns sit at the same bounds one by one (a list of skeleton icons against the loaded rows' icons).
 */
internal fun ComposeContentTestRule.assertAllBoundsKept(
    name: String,
    count: Int,
    find: () -> SemanticsNodeInteractionCollection,
    findAfter: () -> SemanticsNodeInteractionCollection,
    change: () -> Unit,
) {
    waitForIdle()
    val before = (0 until count).map { find()[it].getBoundsInRoot() }
    change()
    waitForIdle()
    val after = findAfter()
    (0 until count).forEach { assertSameBounds("$name $it", before[it], after[it].getBoundsInRoot()) }
}

/**
 * For screens where content above the rows differs between states (a summary, a group heading): reads the lead icons
 * of the first [count] skeleton rows, runs [change], and asserts the loaded rows' icons have the same horizontal
 * position, size and spacing from one row to the next, which is the row height.
 */
internal fun ComposeContentTestRule.assertRowPitchKept(
    name: String,
    count: Int,
    find: () -> SemanticsNodeInteractionCollection,
    findAfter: () -> SemanticsNodeInteractionCollection,
    change: () -> Unit,
) {
    waitForIdle()
    val before = (0 until count).map { find()[it].getBoundsInRoot() }
    change()
    waitForIdle()
    val after = findAfter().let { nodes -> (0 until count).map { nodes[it].getBoundsInRoot() } }
    assertEquals("$name icon left", before[0].left.value, after[0].left.value, ToleranceDp)
    for (index in 1 until count) {
        assertEquals("$name icon $index size", before[index].height(), after[index].height(), ToleranceDp)
        assertEquals(
            "$name row pitch $index",
            before[index].top.value - before[index - 1].top.value,
            after[index].top.value - after[index - 1].top.value,
            ToleranceDp,
        )
    }
}

/** Asserts a skeleton row is as tall as the loaded row it stands in for, with its lead icon at the same offset. */
internal fun ComposeContentTestRule.assertSkeletonRowMatches(
    skeletonRow: () -> SemanticsNodeInteraction,
    skeletonIcon: () -> SemanticsNodeInteraction,
    loadedRow: () -> SemanticsNodeInteraction,
    loadedIcon: () -> SemanticsNodeInteraction,
) {
    waitForIdle()
    val skeleton = skeletonRow().getBoundsInRoot()
    val loaded = loadedRow().getBoundsInRoot()
    assertEquals("skeleton row height", loaded.height(), skeleton.height(), ToleranceDp)
    val skeletonLead = skeletonIcon().getBoundsInRoot()
    val loadedLead = loadedIcon().getBoundsInRoot()
    assertEquals("icon top in row", loadedLead.top.value - loaded.top.value, skeletonLead.top.value - skeleton.top.value, ToleranceDp)
    assertEquals("icon left in row", loadedLead.left.value - loaded.left.value, skeletonLead.left.value - skeleton.left.value, ToleranceDp)
    assertEquals("icon size", loadedLead.height(), skeletonLead.height(), ToleranceDp)
}

private fun assertSameBounds(name: String, before: DpRect, after: DpRect) {
    assertEquals("$name left", before.left.value, after.left.value, ToleranceDp)
    assertEquals("$name top", before.top.value, after.top.value, ToleranceDp)
    assertEquals("$name width", before.width(), after.width(), ToleranceDp)
    assertEquals("$name height", before.height(), after.height(), ToleranceDp)
}

private fun DpRect.width() = (right - left).value

private fun DpRect.height() = (bottom - top).value
