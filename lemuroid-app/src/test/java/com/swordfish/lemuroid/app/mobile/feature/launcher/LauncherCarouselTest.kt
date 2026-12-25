package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.MetaSystemID.GBA
import com.swordfish.lemuroid.lib.library.MetaSystemID.GENESIS
import com.swordfish.lemuroid.lib.library.MetaSystemID.SNES
import com.swordfish.lemuroid.lib.library.db.entity.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class LauncherCarouselTest {
    private fun game(
        id: Int,
        systemId: String,
        title: String,
        fav: Boolean = false,
        cover: String? = "u$id",
    ) = Game(
        id = id,
        fileName = "$title.rom",
        fileUri = "file:///$title.rom",
        title = title,
        systemId = systemId,
        developer = null,
        coverFrontUrl = cover,
        lastIndexedAt = 0,
        isFavorite = fav,
    )

    private fun titles(m: MetaSystemID): String =
        mapOf(GBA to "Game Boy Advance", GENESIS to "Mega Drive", SNES to "Super Nintendo")[m] ?: m.name

    private fun blocks(vararg keys: String): List<LauncherBlock> =
        keys.map {
            if (it ==
                "fav"
            ) {
                LauncherBlock.Favorites(emptyList())
            } else {
                LauncherBlock.System(MetaSystemID.valueOf(it), it, emptyList())
            }
        }

    @Test
    fun favoritesFirstThenAlphabetical() {
        val b = buildBlocks(listOf(game(1, "snes", "B", fav = true), game(2, "gba", "A"), game(3, "md", "C")), ::titles)
        assertEquals(listOf("fav", "GBA", "GENESIS", "SNES"), b.map { it.key })
    }

    @Test
    fun noFavoritesNoFavoritesBlock() =
        assertEquals(
            listOf("SNES"),
            buildBlocks(listOf(game(1, "snes", "A")), ::titles).map {
                it.key
            },
        )

    @Test
    fun segaCdJoinsGenesis() =
        assertEquals(2, buildBlocks(listOf(game(1, "md", "A"), game(2, "scd", "B")), ::titles).single().games.size)

    @Test
    fun gamesSortedByTitle() =
        assertEquals(
            listOf(
                "A",
                "B",
            ),
            buildBlocks(listOf(game(1, "snes", "B"), game(2, "snes", "A")), ::titles).single().games.map {
                it.title
            },
        )

    @Test
    fun unknownSystemIsSkipped() =
        assertEquals(
            listOf("SNES"),
            buildBlocks(listOf(game(1, "xyz", "A"), game(2, "snes", "B")), ::titles).map {
                it.key
            },
        )

    @Test
    fun emptyLibraryNoBlocks() = assertEquals(emptyList<LauncherBlock>(), buildBlocks(emptyList(), ::titles))

    @Test
    fun reselectKeepsSameKey() = assertEquals(2, reselect("SNES", 0, blocks("fav", "GBA", "SNES")))

    @Test
    fun reselectMissingKeyClampsIndex() = assertEquals(1, reselect("fav", 3, blocks("GBA", "SNES")))

    @Test
    fun reselectEmpty() = assertEquals(0, reselect("SNES", 2, emptyList()))

    @Test
    fun wrapNegative() = assertEquals(4, wrap(-1, 5))

    @Test
    fun tilesNoRepeatWhenFew() = assertEquals(listOf(0, 1), visibleTiles(selected = 0, size = 2))

    @Test
    fun tilesOneBlock() = assertEquals(listOf(0), visibleTiles(0, 1))

    @Test
    fun tilesWrapAround() = assertEquals(listOf(6, 0, 1, 2, 3, 4), visibleTiles(0, 7))

    @Test
    fun featuredCyclesOnlyGamesWithCover() {
        val b =
            LauncherBlock.Favorites(
                listOf(game(1, "snes", "A"), game(2, "snes", "B", cover = null), game(3, "snes", "C")),
            )
        assertEquals(listOf(1, 3, 1), (0..2).map { featuredGame(b, it)!!.id })
    }

    @Test
    fun featuredNoCoverReturnsFirst() =
        assertEquals(7, featuredGame(LauncherBlock.Favorites(listOf(game(7, "snes", "A", cover = null))), 5)!!.id)

    @Test
    fun surpriseEmptyIsNull() = assertNull(surprise(emptyList(), Random(1)))

    @Test
    fun everyMetaSystemHasInfo() = MetaSystemID.entries.forEach { assertNotNull(it.name, LauncherSystems.info(it)) }
}
