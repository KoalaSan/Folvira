package com.aiyu.findex.core.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FindexStoreTest {
    @Test fun binAndVaultFilesAreLeftOut() {
        assertTrue(isInFindexStore("/storage/emulated/0/.FindexTrash/clip.mp4"))
        assertTrue(isInFindexStore("/storage/1234-5678/.FindexTrash/folder/clip.mp4"))
        assertTrue(isInFindexStore("/storage/emulated/0/.FindexVault/blob"))
        assertTrue(isInFindexStore("/storage/emulated/0/.FolviraVault/blob"))
        assertTrue(isInFindexStore("/storage/emulated/0/.FolviraTrash/clip.mp4"))
    }

    @Test fun otherFilesStay() {
        assertFalse(isInFindexStore("/storage/emulated/0/DCIM/clip.mp4"))
        assertFalse(isInFindexStore("/storage/emulated/0/Notes.FindexTrash/a.txt"))
    }
}
