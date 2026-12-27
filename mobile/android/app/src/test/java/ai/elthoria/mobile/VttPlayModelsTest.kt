package ai.elthoria.mobile

import ai.elthoria.mobile.ui.VttPlayParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VttPlayModelsTest {

    @Test
    fun pathfinder5105DiagonalDistanceMatchesRules() {
        assertEquals(0, VttPlayParsers.distance5105Feet(2, 2, 2, 2))
        assertEquals(5, VttPlayParsers.distance5105Feet(2, 2, 3, 3))
        assertEquals(15, VttPlayParsers.distance5105Feet(2, 2, 4, 4))
        assertEquals(20, VttPlayParsers.distance5105Feet(2, 2, 5, 5))
        assertEquals(25, VttPlayParsers.distance5105Feet(0, 0, 5, 0))
    }

    @Test
    fun parsesKompileDashboardV1Payload() {
        val json = """
            {
              "ok": true,
              "data": {
                "schemaVersion": "kompile.dashboard.v1",
                "status": "READY",
                "game": {"name": "Sunspire", "system": "Pathfinder 1e"},
                "character": {"status": "ACTIVE", "name": "Kaelen", "level": 4, "ancestry": "Elf Ranger", "currentHp": 27, "maxHp": 34, "ac": 18},
                "world": {"status": "ACTIVE", "name": "Eldermere", "week": 5, "season": "Spring"},
                "scene": {"status": "ACTIVE", "title": "Crypt Ambush", "location": "Iron Citadel"},
                "combat": {"status": "ACTIVE", "name": "Crypt Ambush", "round": 2, "turn": 1, "combatants": 3, "currentActor": "Kaelen"},
                "map": {"status": "ACTIVE", "hex": "5,4", "location": "Sunspire Atlas"}
              }
            }
        """.trimIndent()
        val parsed = VttPlayParsers.parseDashboard(json)
        assertNotNull(parsed)
        assertEquals("Sunspire", parsed!!.campaignName)
        assertTrue(parsed.heroActive)
        assertEquals("Kaelen", parsed.heroName)
        assertEquals(27, parsed.heroCurrentHp)
        assertEquals(34, parsed.heroMaxHp)
        assertTrue(parsed.combatActive)
        assertEquals(2, parsed.combatRound)
        assertEquals("Kaelen", parsed.currentActor)
        assertEquals("5,4", parsed.mapHex)
    }

    @Test
    fun parsesHexMapAndTacticalBoardPayloads() {
        val hexJson = """
            {
              "ok": true,
              "data": {
                "mapId": "atlas-1",
                "title": "Sunspire Atlas",
                "campaign": "Pathfinder 1e",
                "width": 2,
                "height": 1,
                "tiles": [
                  {"q": 0, "r": 0, "terrain": "FOREST", "name": "Whispering Wood", "poiType": "SHRINE", "explored": true},
                  {"q": 1, "r": 0, "terrain": "MOUNTAIN", "explored": false}
                ]
              }
            }
        """.trimIndent()
        val hexMap = VttPlayParsers.parseHexMap(hexJson)
        assertNotNull(hexMap)
        assertEquals(2, hexMap!!.tiles.size)
        assertEquals("Whispering Wood", hexMap.tiles[0].name)
        assertEquals("SHRINE", hexMap.tiles[0].poiType)

        val boardJson = """
            {
              "ok": true,
              "data": {
                "boardId": "crypt-1",
                "name": "Dungeon Battlemap",
                "biome": "dungeon",
                "width": 4,
                "height": 3,
                "cells": "####\n#..#\n####",
                "fogOfWarEnabled": true,
                "revealedCells": ["1,1", "2,1"],
                "subjects": [{"id": "pc-hero", "kind": "CHARACTER", "name": "Aric", "x": 1, "y": 1, "speedFeet": 30}]
              }
            }
        """.trimIndent()
        val board = VttPlayParsers.parseTacticalBoard(boardJson)
        assertNotNull(board)
        assertEquals(4, board!!.width)
        assertEquals(3, board.cells.size)
        assertTrue(board.fogOfWarEnabled)
        assertEquals(2, board.revealedCells.size)
        assertEquals(1, board.tokens.size)
        assertEquals("Aric", board.tokens[0].name)
    }

    @Test
    fun diceRollStaysWithinBoundsAndFormatsChatMessage() {
        val roll = VttPlayParsers.rollDie(20, 5)
        assertTrue(roll.raw in 1..20)
        assertEquals(roll.raw + 5, roll.total)
        assertTrue(roll.chatMessage().contains("1d20+5"))
    }
}
