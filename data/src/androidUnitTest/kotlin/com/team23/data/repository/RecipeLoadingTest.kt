package com.team23.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.team23.data.dataModule
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.recipe.usecase.TEMP_RECIPE_ID
import data.AppDatabase
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.IOException
import java.sql.SQLException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeLoadingTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { AppDatabase.Schema.create(it) }
    private val database = AppDatabase(driver)
    private val queries = database.appDatabaseQueries
    private val requestCount = AtomicInteger()
    private var beforeResponse: suspend () -> Unit = {}
    private val client = HttpClient(MockEngine {
        requestCount.incrementAndGet()
        beforeResponse()
        respond(RECIPE_HTML)
    })
    private val app = koinApplication {
        modules(dataModule, module {
            single { database }
            single { client }
        })
    }
    private val recipes = app.koin.get<RecipeRepository>()

    @AfterTest
    fun close() {
        client.close()
        app.close()
        driver.close()
    }

    @Test
    fun overlappingLoadsDownloadOneCopyAndKeepRepeatedSourceRows() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        beforeResponse = {
            started.complete(Unit)
            release.await()
        }

        val home = async { recipes.loadFullRecipeByIdFromNeuracrIfNeeded(RECIPE_ID) }
        started.await()
        val detail = async(start = CoroutineStart.UNDISPATCHED) {
            recipes.loadFullRecipeByIdFromNeuracrIfNeeded(RECIPE_ID)
        }
        release.complete(Unit)
        home.await()
        detail.await()
        recipes.loadFullRecipeByIdFromNeuracrIfNeeded(RECIPE_ID)

        assertEquals(1, requestCount.get())
        assertSourceRows(recipes.getFullRecipeById(RECIPE_ID)!!)
    }

    @Test
    fun interruptedWriteRollsBackAndCanBeRetried() = runBlocking {
        driver.execute(null, """
            CREATE TRIGGER fail_step BEFORE INSERT ON InstructionDataModel
            BEGIN SELECT RAISE(ABORT, 'write failed'); END
        """.trimIndent(), 0)
        assertFailsWith<SQLException> { recipes.loadFullRecipeByIdFromNeuracrIfNeeded(RECIPE_ID) }
        assertNull(recipes.getFullRecipeById(RECIPE_ID))
        assertTrue(queries.selectIngredientsByRecipeId(RECIPE_ID).executeAsList().isEmpty())

        driver.execute(null, "DROP TRIGGER fail_step", 0)
        recipes.loadFullRecipeByIdFromNeuracrIfNeeded(RECIPE_ID)
        assertSourceRows(recipes.getFullRecipeById(RECIPE_ID)!!)
    }

    @Test
    fun upgradeRepairsSuspectDownloadsAfterConnectivityReturns() = runBlocking {
        val ids = listOf("ingredients", "steps", "both", "clean", "local")
        for (id in ids) {
            recipes.loadFullRecipeByIdFromNeuracrIfNeeded(id)
            // Start with just one ingredient so each case has the intended kind of duplication.
            queries.deleteIngredientByRecipeId(id)
            queries.insertIngredient(id, "salt", null, null)
            if (id in listOf("ingredients", "both", "local")) queries.insertIngredient(id, "salt", null, null)
            if (id in listOf("steps", "both", "local")) queries.insertInstruction(id, "Mix", 0)
        }
        driver.execute(null, "UPDATE BaseRecipeDataModel SET isSourceLocal = 1 WHERE href = 'local'", 0)
        queries.insertFavorite("both")
        queries.insertGroceryListItem("both", 4)
        driver.execute(null, "ALTER TABLE BaseRecipeDataModel DROP COLUMN needsRefresh", 0)
        AppDatabase.Schema.migrate(driver, 3, 4)

        for (id in ids) {
            val flagged = queries.selectBaseRecipeByHref(id).executeAsOne().needsRefresh
            assertEquals(if (id in listOf("local", "clean")) 0L else 1L, flagged, id)
        }
        beforeResponse = { throw IOException("offline") }
        recipes.loadFullRecipeByIdFromNeuracrIfNeeded("both")
        assertEquals(3, recipes.getFullRecipeById("both")!!.instructions.size)
        assertEquals(1L, queries.selectBaseRecipeByHref("both").executeAsOne().needsRefresh)

        beforeResponse = {}
        val beforeRepair = requestCount.get()
        for (id in ids) recipes.loadFullRecipeByIdFromNeuracrIfNeeded(id)
        for (id in listOf("ingredients", "steps", "both")) {
            assertSourceRows(recipes.getFullRecipeById(id)!!)
            assertEquals(0L, queries.selectBaseRecipeByHref(id).executeAsOne().needsRefresh)
        }
        assertEquals(3, requestCount.get() - beforeRepair)
        assertTrue(recipes.getFullRecipeById("both")!!.isFavorite)
        assertEquals(4L, queries.selectAllGroceryListItems().executeAsOne().servingsAmount)
        assertEquals(3, recipes.getFullRecipeById("local")!!.instructions.size)
    }

    @Test
    fun editingAndSavingBackToTheSameIdReplacesAllChildRows() = runBlocking {
        recipes.loadFullRecipeByIdFromNeuracrIfNeeded(RECIPE_ID)
        val draft = recipes.getFullRecipeById(RECIPE_ID)!!.copy(
            id = TEMP_RECIPE_ID,
            source = RecipeDomainModel.Source.Local.Temporary,
        )
        recipes.updateRecipe(draft)
        recipes.saveRecipe("saved")
        recipes.setRecipeBackToTemp("saved")
        recipes.setRecipeBackToTemp("saved")
        recipes.saveRecipe("saved")
        assertSourceRows(recipes.getFullRecipeById("saved")!!)
    }

    private fun assertSourceRows(recipe: RecipeDomainModel.Full) {
        assertEquals(listOf("salt", "salt"), recipe.ingredients.map { it.label })
        assertEquals(listOf("Mix", "Mix"), recipe.instructions.map { it.label })
        assertEquals(listOf(1, 2), recipe.instructions.map { it.order })
        assertEquals(1, recipe.tags.size)
    }
}

private const val RECIPE_ID = "/recipes/test.html"
private const val RECIPE_HTML = """
    <div class="main__content">
      <h1>Test recipe</h1><p>January 1, 2025 - Written by Test</p>
      <ul><li class="tag-list__element">test</li></ul>
      <ingredient-list servingnumber="2">
        <ingredient-item name="salt"></ingredient-item><ingredient-item name="salt"></ingredient-item>
      </ingredient-list>
      <section class="recipe__instructions"><h2>Instructions</h2>
        <div><ol><li>Mix</li><li>Mix</li></ol></div>
      </section>
    </div>
"""
