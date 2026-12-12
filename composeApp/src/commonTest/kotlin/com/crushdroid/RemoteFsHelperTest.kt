package com.crushdroid

import com.crushdroid.util.RemoteFsHelper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteFsHelperTest {

    @Test
    fun quotesSingleQuotesAndSpacesSafely() {
        assertEquals("'hello world'", RemoteFsHelper.shQuote("hello world"))
        assertEquals("'it'\\''s a dir'", RemoteFsHelper.shQuote("it's a dir"))
    }

    @Test
    fun handlesParentJoinAndRootAcrossPosixAndWindows() {
        assertTrue(RemoteFsHelper.isRootPath("/"))
        assertTrue(RemoteFsHelper.isRootPath("C:\\"))
        assertTrue(RemoteFsHelper.isRootPath("C:/"))
        assertFalse(RemoteFsHelper.isRootPath("/home/user"))
        assertFalse(RemoteFsHelper.isRootPath("C:\\Users\\ch"))

        assertEquals("/home", RemoteFsHelper.parentPath("/home/user"))
        assertEquals("/", RemoteFsHelper.parentPath("/home"))
        assertEquals("C:\\Users", RemoteFsHelper.parentPath("C:\\Users\\ch"))
        assertEquals("C:\\", RemoteFsHelper.parentPath("C:\\Users"))

        assertEquals("/home/user/proj", RemoteFsHelper.joinPath("/home/user", "proj"))
        assertEquals("C:\\Users\\ch\\proj", RemoteFsHelper.joinPath("C:\\Users\\ch", "proj"))
    }

    @Test
    fun validatesFolderNamesRejectingTraversal() {
        assertEquals("my-app", RemoteFsHelper.validateFolderName("  my-app  "))
        assertEquals("a/b", RemoteFsHelper.validateFolderName("a/b/"))
        assertNull(RemoteFsHelper.validateFolderName(""))
        assertNull(RemoteFsHelper.validateFolderName("."))
        assertNull(RemoteFsHelper.validateFolderName(".."))
        assertNull(RemoteFsHelper.validateFolderName("foo/../bar"))
    }

    @Test
    fun parsesListingAndCreatedPathOutput() {
        val raw = """
            __CRUSH_PWD__/home/dev/projects
            __CRUSH_DIR__.git
            __CRUSH_DIR__zebra
            __CRUSH_DIR__Alpha
            __CRUSH_DIR__.hidden
        """.trimIndent()

        val listing = RemoteFsHelper.parseListingOutput(raw, "/fallback")
        assertEquals("/home/dev/projects", listing.currentPath)
        // Non-hidden sorted case-insensitively first, hidden sorted after
        assertEquals(listOf("Alpha", "zebra", ".git", ".hidden"), listing.directories)

        val created = RemoteFsHelper.parseCreatedPath("\u001B[32m__CRUSH_PWD__/home/dev/projects/new-repo\u001B[0m\n")
        assertEquals("/home/dev/projects/new-repo", created)
    }
}
