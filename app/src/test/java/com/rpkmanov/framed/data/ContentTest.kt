package com.rpkmanov.framed.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {

    @Test
    fun filmLooksAreCompleteAndUnique() {
        assertEquals(10, FilmLooks.all.size)
        assertEquals(FilmLooks.all.size, FilmLooks.all.map { it.id }.toSet().size)
        for (look in FilmLooks.all) {
            assertTrue(look.name.isNotBlank())
            assertTrue(look.tagline.isNotBlank())
            assertEquals(3, look.swatch.size)
            assertEquals(look.adjustments.clamped(), look.adjustments)
        }
    }

    @Test
    fun filmLookFallbackReturnsNatural() {
        assertEquals(FilmLooks.natural, FilmLooks.byId("missing"))
        assertEquals(FilmLooks.natural, FilmLooks.byId(null))
        assertEquals("Silver Mono", FilmLooks.byId("mono").name)
        assertEquals(-1f, FilmLooks.byId("mono").adjustments.saturation, 0.0001f)
    }

    @Test
    fun compositionLessonsAreComplete() {
        val lessons = LearnContent.lessons
        assertEquals(8, lessons.size)
        assertEquals(8, lessons.map { it.id }.toSet().size)
        assertEquals(LessonDiagram.entries.toSet(), lessons.map { it.diagram }.toSet())
        for (lesson in lessons) {
            assertTrue(lesson.title.isNotBlank())
            assertTrue(lesson.kicker.isNotBlank())
            assertTrue(lesson.summary.isNotBlank())
            assertTrue(lesson.body.isNotBlank())
            assertTrue(lesson.drill.isNotBlank())
            assertEquals(3, lesson.checks.size)
            assertTrue(lesson.checks.all { it.isNotBlank() })
        }
        assertEquals("thirds", LearnContent.lesson("thirds")?.id)
        assertNull(LearnContent.lesson("unknown"))
        assertNull(LearnContent.lesson(null))
    }

    @Test
    fun poseLibraryCoversEveryCategory() {
        val poses = LearnContent.poses
        assertEquals(30, poses.size)
        assertEquals(30, poses.map { it.id }.toSet().size)
        assertEquals(PoseCategory.entries.toSet(), poses.map { it.category }.toSet())
        for (category in PoseCategory.entries) {
            assertTrue(category.label.isNotBlank())
            assertTrue("${category.name} needs poses", poses.any { it.category == category })
        }
        for (pose in poses) {
            assertTrue(pose.name.isNotBlank())
            assertTrue(pose.cue.isNotBlank())
            assertTrue(pose.tip.isNotBlank())
        }
        assertEquals(poses.first(), LearnContent.pose(poses.first().id))
        assertNull(LearnContent.pose("missing"))
    }

    @Test
    fun distinctPoseShapesAndMirroringAreUsed() {
        val shapes = LearnContent.poses.map { it.shape }.toSet()
        assertTrue(shapes.size >= 16)
        assertTrue(LearnContent.poses.any { it.mirrored })
        assertTrue(LearnContent.poses.any { !it.mirrored })
        assertEquals(PoseCategory.entries.toList(), LearnContent.poseCategories)
    }

    @Test
    fun libraryItemHelpersWork() {
        val item = LibraryItem(
            id = "F1",
            createdAt = 1L,
            updatedAt = 2L,
            lookId = "faded",
            adjustments = FilmLooks.byId("faded").adjustments,
            frameStyle = FrameStyle.PAPER,
            dateStamp = true,
            favorite = false,
            metadata = PhotoMetadata(capturedAt = 123L, width = 1200, height = 1600),
        )
        assertEquals("faded", item.lookId)
        assertFalse(item.favorite)
        assertEquals("PAPER", item.frameStyle.name)
        assertEquals(3f / 4f, AspectOption.THREE_FOUR.ratio, 0.0001f)
        assertEquals("3:4", AspectOption.THREE_FOUR.label)
        assertEquals(1200, item.metadata.width)
    }
}
