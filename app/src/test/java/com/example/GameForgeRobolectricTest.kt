package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.LocalSceneCommandEngine
import com.example.data.demo.ForestAdventureDemoFactory
import com.example.data.local.GameForgeDatabase
import com.example.data.local.StudioPreferences
import com.example.data.model.AiChatMessage
import com.example.data.model.CameraMode
import com.example.data.model.GameSettings
import com.example.data.model.GameType
import com.example.data.model.ObjectType
import com.example.data.model.ProjectJsonCodec
import com.example.data.model.ProjectOrigin
import com.example.data.model.Vec3
import com.example.data.repository.ProjectRepository
import com.example.export.ProjectExporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameForgeRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: GameForgeDatabase
    private lateinit var prefs: StudioPreferences
    private lateinit var repo: ProjectRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GameForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = StudioPreferences(context)
        prefs.setDemoSeeded(false)
        repo = ProjectRepository(context, db.projectDao(), db.chatDao(), db.activityDao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun app_name_is_gameforge_studio() {
        assertEquals("GameForge Studio", context.getString(R.string.app_name))
    }

    @Test
    fun forest_demo_seeds_and_has_playable_world_objects() = runTest {
        repo.ensureDemoSeeded()
        val demo = repo.getProject(ForestAdventureDemoFactory.DEMO_PROJECT_ID)
        assertNotNull(demo)
        assertEquals(ProjectOrigin.SAMPLE_DEMO, demo!!.origin)
        val types = demo.activeScene.objects.map { it.type }.toSet()
        assertTrue(ObjectType.GROUND in types)
        assertTrue(ObjectType.WATER in types)
        assertTrue(ObjectType.BRIDGE in types)
        assertTrue(ObjectType.MOUNTAIN in types)
        assertTrue(ObjectType.TREE in types)
        assertTrue(ObjectType.HOUSE in types)
        assertTrue(ObjectType.PLAYER_SPAWN in types)
        assertTrue(ObjectType.CAMERA in types)
        assertTrue(ObjectType.LIGHT in types)
        assertTrue(demo.scripts.isNotEmpty())
    }

    @Test
    fun create_save_reopen_modify_position_and_delete_project() = runTest {
        val created = ForestAdventureDemoFactory.createBlank3D("Test Valley")
        repo.saveProject(created, "Created")

        val reopened = repo.getProject(created.id)
        assertNotNull(reopened)
        assertEquals("Test Valley", reopened!!.name)

        // Move player spawn object and save
        val moved = reopened.withUpdatedActiveScene { scene ->
            scene.copy(
                objects = scene.objects.map {
                    if (it.type == ObjectType.PLAYER_SPAWN) it.copy(position = Vec3(4.5f, 1.2f, -3.0f)) else it
                }
            )
        }
        repo.saveProject(moved, "Moved Player")

        val reloaded = repo.getProject(created.id)!!
        val playerObj = reloaded.activeScene.objects.first { it.type == ObjectType.PLAYER_SPAWN }
        assertEquals(4.5f, playerObj.position.x, 0.01f)
        assertEquals(1.2f, playerObj.position.y, 0.01f)
        assertEquals(-3.0f, playerObj.position.z, 0.01f)

        // Duplicate & Delete
        val dup = repo.duplicateProject(created.id)
        assertNotNull(dup)
        assertTrue(dup!!.name.contains("Copy"))
        repo.deleteProject(created.id)
        assertEquals(null, repo.getProject(created.id))
    }

    @Test
    fun project_json_schema_validation_rejects_bad_json_and_roundtrips_valid() {
        val bad = ProjectJsonCodec.parseAndValidate("{not valid json")
        assertFalse(bad.isValid)
        assertTrue(bad.errors.isNotEmpty())

        val missingScenes = ProjectJsonCodec.parseAndValidate("""{"name":"Empty"}""")
        assertFalse(missingScenes.isValid)

        val demo = ForestAdventureDemoFactory.createForestAdventureDemo()
        val json = ProjectJsonCodec.toJson(demo, pretty = true)
        val parsed = ProjectJsonCodec.parseAndValidate(json)
        assertTrue(parsed.isValid)
        assertEquals(demo.name, parsed.project!!.name)
        assertEquals(demo.totalObjectCount, parsed.project!!.totalObjectCount)
    }

    @Test
    fun offline_demo_scene_commands_mutate_project_data() {
        val demo = ForestAdventureDemoFactory.createForestAdventureDemo()
        val treeCountBefore = demo.activeScene.objects.count { it.type == ObjectType.TREE }
        val res = LocalSceneCommandEngine.applyLocalDemoCommand(
            demo,
            "Add 5 trees around the river, make the mountains taller, change the sky to sunset, make the player move faster, and switch to first person"
        )
        assertNotNull(res)
        assertTrue(res!!.isDemoMode)
        val updated = res.updatedProject
        assertEquals(treeCountBefore + 5, updated.activeScene.objects.count { it.type == ObjectType.TREE })
        assertEquals("Sunset", updated.activeScene.environment.timeOfDay)
        assertEquals(CameraMode.FIRST_PERSON, updated.settings.cameraMode)
        assertTrue(updated.player.moveSpeed > demo.player.moveSpeed)
    }

    @Test
    fun export_project_zip_contains_all_required_entries() {
        val demo = ForestAdventureDemoFactory.createForestAdventureDemo()
        val zipBytes = ProjectExporter.buildZipBytesForTest(demo)
        assertTrue(zipBytes.isNotEmpty())

        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue("project.json" in entries)
        assertTrue(entries.any { it.startsWith("scenes/") && it.endsWith(".json") })
        assertTrue(entries.any { it.startsWith("scripts/") })
        assertTrue("assets_manifest.json" in entries)
        assertTrue("preview/index.html" in entries)
        assertTrue("README.md" in entries)
        assertTrue("ANDROID_BUILD_INFO.txt" in entries)
    }

    @Test
    fun chat_history_persists_per_project_and_offline_2d_templates_work() = runTest {
        val p2d = ForestAdventureDemoFactory.create2DTemplate("platformer_2d")
        assertEquals(GameType.TWO_D, p2d.settings.gameType)
        repo.saveProject(p2d)
        repo.addChatMessage(AiChatMessage(projectId = p2d.id, role = "user", text = "Add coins"))
        val msgs = repo.observeChat(p2d.id).first()
        assertEquals(1, msgs.size)
        assertEquals("Add coins", msgs.first().text)

        val demoGen = ForestAdventureDemoFactory.createLocalDemoFromPrompt(
            "Sunset desert with village",
            GameSettings(gameType = GameType.THREE_D)
        )
        assertEquals(ProjectOrigin.DEMO_GENERATED, demoGen.origin)
        assertEquals("Sunset", demoGen.activeScene.environment.timeOfDay)
    }
}
