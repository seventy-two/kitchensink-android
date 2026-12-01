package io.github.seventytwo.kitchensink.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    @Test
    fun parsesTimes() {
        assertEquals(0L, parseTime("1970-01-01T00:00:00Z"))
        assertEquals(1791655651L, parseTime("2026-10-10T18:07:31.499738752Z"))
        assertEquals(1791655651L, parseTime("2026-10-10T19:07:31+01:00"))
        assertEquals(1791655651L, parseTime("2026-10-10T13:07:31.5-05:00"))
        assertEquals(951782400L, parseTime("2000-02-29T00:00:00Z"))
        assertEquals(-62135596800L, parseTime("0001-01-01T00:00:00Z")) // Go's zero time
        assertEquals(0L, parseTime(""))
        assertEquals(0L, parseTime("2026-10-10 18:07:31Z"))
        assertEquals(0L, parseTime("2026-10-10T18:07:31")) // no zone
    }

    @Test
    fun saysHowLongAgo() {
        assertEquals("just now", ago(1000, 1030))
        assertEquals("4m ago", ago(1000, 1000 + 4 * 60 + 59))
        assertEquals("2h ago", ago(1000, 1000 + 2 * 3600))
        assertEquals("3d ago", ago(1000, 1000 + 3 * 86400 + 5))
        assertEquals("never", ago(0, 1000))
    }

    @Test
    fun parsesSnapshots() {
        val s = parseSnapshot(
            """{
            "monitor": "weather", "kind": "weather", "title": "Weather",
            "updated": "2026-10-10T18:07:31Z", "error": "site down", "subtitle": "Mazda3 · Automatic", "timely": true,
            "blocks": [
                {"type": "stats", "title": "Bristol", "stats": [
                    {"label": "Now", "value": "13°C", "detail": "Clear", "tone": "accent", "series": [0, 0.4, 1.5], "icon": "rain", "level": 1.4}
                ]},
                {"type": "table", "columns": [{"title": "Day"}, {"title": "High", "align": "right", "fill": true}],
                 "rows": [[{"text": "Today", "url": "https://example.com", "detail": "dry"}, {"text": "15°", "tone": "bad"}]]},
                {"type": "list", "items": [{"title": "Car", "image": "https://example.com/a.jpg", "tone": "warn"}]},
                {"type": "text", "text": "hello", "unknown": {"nested": true}},
                {"type": "checklist", "addHint": "Add a task…", "switch": true, "items": [{"id": "a1", "title": "Bins", "done": true}, {"id": "b2", "title": "Post", "slider": {"value": 140, "action": "brightness", "hint": "Brightness"}, "colour": {"value": "#ff8000", "action": "colour", "wheel": true, "presets": [{"label": "Warm white", "value": "2700K", "show": "#ffa757"}]}}]}
            ],
            "summary": [{"label": "Now", "value": "13°C", "tone": "good", "series": [1, 2]}, {"label": "Rain"}],
            "summaryStyle": "chips"
        }""",
        )
        assertEquals("weather", s.monitor)
        assertEquals("site down", s.error)
        assertEquals("Mazda3 · Automatic", s.subtitle)
        assertTrue(s.timely)
        assertEquals(1791655651L, s.updated)
        assertEquals(5, s.blocks.size)
        assertEquals("Add a task…", s.blocks[4].addHint)
        assertEquals("a1", s.blocks[4].items[0].id)
        assertTrue(s.blocks[4].items[0].done)
        assertFalse(s.blocks[4].items[1].done)
        assertTrue(s.blocks[4].switches)
        assertNull(s.blocks[4].items[0].slider)
        assertNull(s.blocks[4].items[0].colour)
        assertEquals(Slider(100, "brightness", "Brightness"), s.blocks[4].items[1].slider)
        assertEquals(
            Colour("#ff8000", "colour", true, listOf(Swatch("Warm white", "2700K", "#ffa757"))),
            s.blocks[4].items[1].colour,
        )
        assertEquals(0xff8000, parseHexColour("#ff8000"))
        assertEquals("#ff8000", hexColour(0xff8000))
        assertNull(parseHexColour("ff8000"))
        assertNull(parseHexColour("#ff80zz"))
        val now = s.blocks[0].stats[0]
        assertEquals("13°C", now.value)
        assertEquals(Tone.Accent, now.tone)
        assertEquals(listOf(0f, 0.4f, 1.5f), now.series)
        assertEquals("rain", now.icon)
        assertEquals(1f, now.level) // clamped
        assertEquals(null, s.summary[1].level)
        assertEquals(Align.Right, s.blocks[1].columns[1].align)
        assertFalse(s.blocks[1].columns[0].fill)
        assertTrue(s.blocks[1].columns[1].fill)
        assertEquals("chips", s.summaryStyle)
        assertEquals(Tone.Good, s.summary[0].tone)
        assertEquals("https://example.com", s.blocks[1].rows[0][0].url)
        assertEquals("dry", s.blocks[1].rows[0][0].detail)
        assertEquals(Tone.Bad, s.blocks[1].rows[0][1].tone)
        assertEquals(Tone.Warn, s.blocks[2].items[0].tone)
        assertEquals("hello", s.blocks[3].text)

        // Wrong types and missing fields don't throw.
        val odd = parseSnapshot("""{"monitor": 5, "blocks": {"x": 1}, "timely": "yes", "summary": [3, "x"]}""")
        assertFalse(odd.timely)
        assertEquals("", odd.monitor)
        assertTrue(odd.blocks.isEmpty())
        assertEquals(2, odd.summary.size)
        assertEquals(0L, parseSnapshot("""{"updated": "0001-01-01T00:00:00Z"}""").updated)
    }

    @Test
    fun parsesEvents() {
        val e = parseEvent(
            """{"id": 42, "monitor": "nfl", "key": "final:1", "time": "2026-10-10T18:07:31Z",
                "title": "Final: TB 24 – 16 DAL", "priority": "high", "quiet": true}""",
        )
        assertEquals(42L, e.id)
        assertEquals("Final: TB 24 – 16 DAL", e.title)
        assertEquals(1791655651L, e.time)
        assertEquals(Priority.High, e.priority)
        assertTrue(e.quiet)
        assertEquals(Priority.Normal, parseEvent("{}").priority)
    }

    @Test
    fun hidesPrivateFigures() {
        val s = parseSnapshot(
            """{
            "monitor": "stocks",
            "summary": [{"label": "Today", "value": "+£10", "private": true}, {"label": "AMD", "value": "+1%"}],
            "blocks": [
                {"type": "stats", "private": true, "stats": [{"label": "Portfolio", "value": "£1,000"}]},
                {"type": "stats", "stats": [{"label": "Mine", "value": "£5", "private": true}, {"label": "Public", "value": "1"}]},
                {"type": "stats", "stats": [{"label": "Only mine", "value": "£5", "private": true}]},
                {"type": "table", "private": true, "columns": [{"title": "Day"}]},
                {"type": "table", "columns": [{"title": "Symbol"}]}
            ]}""",
        )
        assertTrue(s.hasPrivate())
        val hidden = s.withoutPrivate()
        assertFalse(hidden.hasPrivate())
        assertEquals(listOf("AMD"), hidden.summary.map { it.label })
        // The private blocks go, as does a stats block left with nothing.
        assertEquals(listOf("stats", "table"), hidden.blocks.map { it.type })
        assertEquals(listOf("Public"), hidden.blocks[0].stats.map { it.label })
        assertEquals("Symbol", hidden.blocks[1].columns[0].title)
    }

    @Test
    fun readsCellActions() {
        val s = parseSnapshot(
            """{"blocks": [{"type": "table", "columns": [{"title": "Item"}, {"title": ""}],
                 "rows": [[{"text": "Milk"}, {"text": "", "action": {"type": "used", "id": "a1", "label": "Used up"}}],
                          [{"text": "Bread"}, {"text": "", "action": {"label": "no type"}}]]}]}""",
        )
        assertEquals(CellAction("used", "a1", "Used up"), s.blocks[0].rows[0][1].action)
        assertEquals(null, s.blocks[0].rows[0][0].action)
        assertEquals(null, s.blocks[0].rows[1][1].action)
    }

    @Test
    fun readsSummaryBlock() {
        val s = parseSnapshot("""{"summaryBlock": {"type": "table", "columns": [{"title": "Today", "align": "right"}], "rows": [[{"text": "+3"}]]}}""")
        assertEquals("table", s.summaryBlock?.type)
        assertEquals(Align.Right, s.summaryBlock?.columns?.get(0)?.align)
        assertEquals("+3", s.summaryBlock?.rows?.get(0)?.get(0)?.text)
        assertEquals(null, parseSnapshot("{}").summaryBlock)
        val mine = parseSnapshot("""{"summaryBlock": {"type": "table", "private": true}}""")
        assertTrue(mine.hasPrivate())
        assertEquals(null, mine.withoutPrivate().summaryBlock)
    }

    @Test
    fun readsUntilAndExpires() {
        val e = parseEvent("""{"id": 1, "until": "2026-10-12T16:00:00Z", "expires": "2026-10-12T15:30:00Z"}""")
        assertEquals(parseTime("2026-10-12T16:00:00Z"), e.until)
        assertEquals(parseTime("2026-10-12T15:30:00Z"), e.expires)
        assertFalse(e.over(e.expires - 1))
        assertTrue(e.over(e.expires))
        assertFalse(parseEvent("""{"id": 2}""").over(Long.MAX_VALUE))
        assertEquals(0L, e.updated)
        assertEquals(parseTime("2026-12-01T15:42:32Z"), parseEvent("""{"id": 3, "updated": "2026-12-01T15:42:32Z"}""").updated)
    }

    @Test
    fun groupsNumberedSwitches() {
        assertEquals("Hallway", switchGroup("Hallway 2"))
        assertEquals("Living room", switchGroup("Living room 12"))
        assertEquals("", switchGroup("Study"))
        assertEquals("", switchGroup("R2D2"))
        assertEquals("", switchGroup("12"))
    }

    @Test
    fun findsTheSwitchesPanel() {
        val lights = parseSnapshot("""{"monitor": "lights", "summaryBlock": {"type": "checklist", "switch": true, "buttons": true, "items": [{"id": "a", "title": "A"}]}}""")
        val todo = parseSnapshot("""{"monitor": "todo", "summaryBlock": {"type": "checklist", "buttons": true, "items": [{"id": "a", "title": "A"}]}}""")
        assertEquals("lights", switchesPanel(listOf(todo, lights))?.monitor)
        assertEquals(null, switchesPanel(listOf(todo)))
        assertEquals(null, switchesPanel(listOf(lights.copy(background = true))))
    }

    @Test
    fun parsesChipsExtras() {
        val s = parseSnapshot(
            """{"monitor":"stocks","summary":[
              {"label":"Today","value":"+£10","lead":true,"url":"https://example.com"},
              {"label":"NVDA","value":"-3.50%","tone":"bad","tag":"pre","spark":{"points":[1,2,3],"ext":[2.5],"base":1.5,"tone":"good","extTone":"bad","faded":true}},
              {"label":"BP.","value":"+1%","spark":{"points":[1]}},
              {"label":"MU","value":"+1%"}]}""",
        )
        assertTrue(s.summary[0].lead)
        assertEquals("https://example.com", s.summary[0].url)
        val n = s.summary[1]
        assertFalse(n.lead)
        assertEquals("pre", n.tag)
        assertTrue(n.hasSpark)
        assertEquals(Spark(listOf(1f, 2f, 3f), listOf(2.5f), 1.5f, Tone.Good, Tone.Bad, true), n.spark)
        assertFalse(s.summary[2].hasSpark) // one point isn't a line
        assertFalse(s.summary[3].hasSpark)
        assertNull(s.summary[3].spark)
    }

    @Test
    fun summaryOnlyAndBars() {
        val only = parseSnapshot(
            """{"monitor":"claude","subtitle":"Read 2m ago","subtitleHover":true,
              "summary":[{"label":"Week","value":"31%","bar":true,"level":0.31},{"label":"Odd","value":"1","bar":true}]}""",
        )
        assertTrue(only.summaryOnly())
        assertTrue(only.subtitleHover)
        assertTrue(only.summary[0].isBar)
        assertFalse(only.summary[1].isBar) // a bar needs a level
        assertFalse(only.copy(error = "down").summaryOnly())
        assertFalse(parseSnapshot("""{"monitor":"m","summary":[{"label":"a","value":"b"}],"blocks":[{"type":"text","text":"x"}]}""").summaryOnly())
        assertFalse(parseSnapshot("""{"monitor":"m"}""").summaryOnly())
    }
}
