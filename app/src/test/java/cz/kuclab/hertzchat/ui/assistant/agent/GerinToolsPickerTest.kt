package cz.kuclab.hertzchat.ui.assistant.agent

import cz.kuclab.hertzchat.network.agent.AgentTool
import cz.kuclab.hertzchat.network.agent.GerinAgentContract
import cz.kuclab.hertzchat.network.agent.features.AgentSpace
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GerinToolsPickerTest {
    private fun space(id: String = "space-1", name: String = "Aircraft Register") = AgentSpace(
        id = id,
        name = name,
        isPublic = true,
        createdAtEpochMs = 0L,
        updatedAtEpochMs = 0L,
        url = null,
        title = null,
        description = null,
        imageUrl = null,
    )

    @Test
    fun `existing space maps to its real id and name`() {
        assertEquals(
            AgentTool(type = "space", name = "Aircraft Register", id = "space-1"),
            agentSpaceTool(space()),
        )
    }

    @Test
    fun `create space uses the same wire label as the web`() {
        assertEquals(AgentTool(type = "space", name = "New Space"), newSpaceAgentTool())
    }

    @Test
    fun `tile subtitles keep added and unavailable labels`() {
        val tool = agentSpaceTool(space())
        assertEquals(
            "Space",
            toolTileSubtitle(emptyList(), tool, "Space", "Added", "Unavailable"),
        )
        assertEquals(
            "Added",
            toolTileSubtitle(listOf(tool), tool, "Space", "Added", "Unavailable"),
        )
        assertEquals(
            "Unavailable",
            toolTileSubtitle(
                emptyList(),
                agentSpaceTool(space(name = "x".repeat(81))),
                "Space",
                "Added",
                "Unavailable",
            ),
        )
    }

    @Test
    fun `rows reject duplicates invalid tools and the ninth selection`() {
        val candidate = agentSpaceTool(space())
        assertTrue(agentToolRowEnabled(emptyList(), candidate))
        assertFalse(agentToolRowEnabled(listOf(candidate), candidate))
        assertFalse(agentToolRowEnabled(emptyList(), agentSpaceTool(space(name = "x".repeat(81)))))
        assertFalse(agentToolRowEnabled(emptyList(), agentSpaceTool(space(id = "x".repeat(101)))))
        val eight = (1..GerinAgentContract.MAX_TOOLS).map { AgentTool("office", "Word") }
        assertFalse(agentToolRowEnabled(eight, AgentTool(type = "video", name = "Video")))
    }

    @Test
    fun `office video and todo candidates stay valid without ids`() {
        assertTrue(agentToolRowEnabled(emptyList(), AgentTool(type = "office", name = "Word")))
        assertTrue(agentToolRowEnabled(emptyList(), AgentTool(type = "video", name = "Video")))
        assertFalse(agentToolRowEnabled(emptyList(), AgentTool(type = "office", name = "Pages")))
        assertEquals(AgentTool(type = "todo", name = "For me"), todoForMeAgentTool())
        assertEquals(AgentTool(type = "todo", name = "For Gerin"), todoForGerinAgentTool())
        assertTrue(agentToolRowEnabled(emptyList(), todoForMeAgentTool()))
        assertTrue(agentToolRowEnabled(emptyList(), todoForGerinAgentTool()))
        assertFalse(agentToolRowEnabled(listOf(todoForMeAgentTool()), todoForMeAgentTool()))
        assertTrue(agentToolRowEnabled(listOf(todoForMeAgentTool()), todoForGerinAgentTool()))
        // Replacing an active Todo mode remains allowed even at the 8-tool cap
        val sevenPlusTodo = (1..7).map { AgentTool("space", "s$it") } + todoForMeAgentTool()
        assertTrue(agentToolRowEnabled(sevenPlusTodo, todoForGerinAgentTool()))
    }

    @Test
    fun `web-only miniapps cannot be selected in the native composer`() {
        assertFalse(agentToolRowEnabled(emptyList(), AgentTool(type = "miniapp", name = "Calendar")))
    }

    @Test
    fun `popup dismissal returns from subpages before closing root`() {
        assertTrue(agentToolMenuShouldCloseOnDismiss(GerinToolMenuPage.ROOT))
        assertFalse(agentToolMenuShouldCloseOnDismiss(GerinToolMenuPage.SPACES))
        assertFalse(agentToolMenuShouldCloseOnDismiss(GerinToolMenuPage.OFFICE))
        assertFalse(agentToolMenuShouldCloseOnDismiss(GerinToolMenuPage.TODO))
    }

    @Test
    fun `space picker subtitle prefers description then title then date instead of generic Space`() {
        val withDesc = space().copy(description = "Fleet tracker", title = "Other")
        assertEquals("Fleet tracker", spacePickerSubtitle(withDesc))

        val withTitle = space().copy(title = "Czech Aircraft Registry")
        assertEquals("Czech Aircraft Registry", spacePickerSubtitle(withTitle))

        val withSameTitle = space().copy(title = "Aircraft Register")
        assertEquals(null, spacePickerSubtitle(withSameTitle))

        val withTimestamp = space().copy(updatedAtEpochMs = 1798500000000L)
        assertNotNull(spacePickerSubtitle(withTimestamp))

        assertEquals(null, spacePickerSubtitle(space()))
    }

    @Test
    fun `schedule intervals decompose into human days hours and minutes`() {
        assertEquals(ScheduleIntervalHuman(ScheduleIntervalUnit.DAYS, 14), decomposeScheduleIntervalMinutes(20160))
        assertEquals(ScheduleIntervalHuman(ScheduleIntervalUnit.DAYS, 1), decomposeScheduleIntervalMinutes(1440))
        assertEquals(ScheduleIntervalHuman(ScheduleIntervalUnit.HOURS, 2), decomposeScheduleIntervalMinutes(120))
        assertEquals(ScheduleIntervalHuman(ScheduleIntervalUnit.HOURS, 1), decomposeScheduleIntervalMinutes(60))
        assertEquals(ScheduleIntervalHuman(ScheduleIntervalUnit.MINUTES, 45), decomposeScheduleIntervalMinutes(45))
        assertNotNull(parseIsoInstantEpochMsOrNull("2026-12-30T09:34:00.000Z"))
        assertEquals(null, parseIsoInstantEpochMsOrNull("not-a-timestamp"))
    }

    @Test
    fun `all new tool icon paths parse`() {
        listOf(
            HertzIcons.Photos,
            HertzIcons.Files,
            HertzIcons.Spaces,
            HertzIcons.Office,
            HertzIcons.OfficeWord,
            HertzIcons.OfficeExcel,
            HertzIcons.OfficePowerPoint,
            HertzIcons.Video,
            HertzIcons.Plus,
            HertzIcons.Soul,
            HertzIcons.Memory,
            HertzIcons.Calendar,
            HertzIcons.Checklist,
            HertzIcons.Agent,
            HertzIcons.Connectors,
            HertzIcons.Account,
            HertzIcons.File,
            HertzIcons.Bell,
            HertzIcons.Mail,
            HertzIcons.Clock,
            HertzIcons.Globe,
            HertzIcons.Lock,
            HertzIcons.Smartphone,
            HertzIcons.Sliders,
            HertzIcons.Moon,
            HertzIcons.Sparkles,
            HertzIcons.BrainMap,
            HertzIcons.Info,
            HertzIcons.Logout,
            HertzIcons.BarChart,
            HertzIcons.Storage,
            HertzIcons.Update,
            HertzIcons.Search,
            HertzIcons.Rooms,
            HertzIcons.ExternalLink,
            HertzIcons.Cloud,
        ).forEach { assertNotNull(it) }
    }

    @Test
    fun `office tools map to distinct Word, Excel and PowerPoint icons`() {
        val word = agentToolIcon(AgentTool(type = "office", name = "Word"))
        val excel = agentToolIcon(AgentTool(type = "office", name = "Excel"))
        val ppt = agentToolIcon(AgentTool(type = "office", name = "PowerPoint"))
        assertEquals(HertzIcons.OfficeWord, word)
        assertEquals(HertzIcons.OfficeExcel, excel)
        assertEquals(HertzIcons.OfficePowerPoint, ppt)
        assertEquals(3, setOf(word, excel, ppt).size)
    }

    @Test
    fun `cloud file refs enable sending without local upload and map explorer error states`() {
        assertTrue(cz.kuclab.hertzchat.network.agent.canSendAgentMessage("", false, emptyList(), hasCloudRefs = true))
        assertFalse(
            cz.kuclab.hertzchat.network.agent.canSendAgentMessage(
                "",
                false,
                listOf(todoForMeAgentTool()),
                hasCloudRefs = true,
            ),
        )
        assertEquals(ExplorerErrorKind.AUTH_EXPIRED, mapExplorerErrorKind("E_TOKEN_EXPIRED"))
        assertEquals(ExplorerErrorKind.AUTH_EXPIRED, mapExplorerErrorKind("E_LINK_REVOKED"))
        assertEquals(ExplorerErrorKind.AUTH_EXPIRED, mapExplorerErrorKind("NOT_PAIRED"))
        assertEquals(ExplorerErrorKind.NETWORK, mapExplorerErrorKind("FILES_NETWORK_ERROR"))
        assertEquals(ExplorerErrorKind.INVALID_PATH, mapExplorerErrorKind("HTTP_400"))

        val refA = cz.kuclab.hertzchat.network.agent.features.AgentCloudRef("workspace/a/notes.md", "notes.md", false)
        assertEquals("notes.md", cloudRefChipLabel(refA, disambiguate = false))
        assertEquals("a/notes.md", cloudRefChipLabel(refA, disambiguate = true))
    }
}
