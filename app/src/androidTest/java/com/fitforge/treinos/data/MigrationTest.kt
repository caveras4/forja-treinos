package com.fitforge.treinos.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitforge.treinos.data.local.AppDatabase
import com.fitforge.treinos.data.local.MIGRATION_1_2
import com.fitforge.treinos.data.local.MIGRATION_2_3
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migracao1Para2PreservaOsTreinos() {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO workouts (id, name, focus, colorKey, orderIndex, updatedAt) " +
                    "VALUES (1, 'Treino A', 'Peito', 'emerald', 0, 0)"
            )
            close()
        }

        // validateDroppedTables = true: o schema resultante precisa bater com o 2.json.
        val db = helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2)
        db.query("SELECT name FROM workouts").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Treino A", cursor.getString(0))
        }
        db.query("SELECT COUNT(*) FROM workout_exercises").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
    }

    @Test
    fun migracao2Para3PranchaViraTempoEORestoFicaRepeticao() {
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                "INSERT INTO workouts (id, name, focus, colorKey, orderIndex, updatedAt) " +
                    "VALUES (1, 'Treino A', 'Abdômen', 'emerald', 0, 0)"
            )
            execSQL(
                "INSERT INTO exercises (id, name, muscleGroup, mediaPath, isCustom) VALUES " +
                    "('prancha', 'Prancha', 'Abdômen', null, 0), ('leg-press', 'Leg press', 'Quadríceps', null, 0)"
            )
            execSQL(
                "INSERT INTO workout_exercises (workoutId, exerciseId, sets, reps, weightKg, orderIndex) VALUES " +
                    "(1, 'prancha', 3, 45, null, 0), (1, 'leg-press', 4, 10, 120.0, 1)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)
        db.query(
            "SELECT exerciseId, measureType, durationSec, reps FROM workout_exercises ORDER BY orderIndex"
        ).use { cursor ->
            cursor.moveToFirst()
            assertEquals("prancha", cursor.getString(0))
            assertEquals("TIME", cursor.getString(1))
            assertEquals(45, cursor.getInt(2))
            cursor.moveToNext()
            assertEquals("leg-press", cursor.getString(0))
            assertEquals("REPS", cursor.getString(1))
            assertEquals(true, cursor.isNull(2))
            assertEquals(10, cursor.getInt(3))
        }
    }
}
