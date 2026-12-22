package com.fitforge.treinos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasureTypeTest {

    @Test
    fun `prancha e cardio comecam por tempo, o resto por repeticao`() {
        assertEquals(MeasureType.TIME, MeasureType.defaultFor("prancha", "Abdômen"))
        assertEquals(MeasureType.TIME, MeasureType.defaultFor("prancha-lateral", "Abdômen"))
        assertEquals(MeasureType.TIME, MeasureType.defaultFor("custom-esteira", MuscleGroups.CARDIO))
        assertEquals(MeasureType.REPS, MeasureType.defaultFor("supino-reto-barra", "Peito"))
        assertEquals(MeasureType.REPS, MeasureType.defaultFor("desconhecido", null))
    }

    @Test
    fun `chave do json ida e volta`() {
        MeasureType.entries.forEach { assertEquals(it, MeasureType.fromJsonKey(it.jsonKey)) }
        assertNull(MeasureType.fromJsonKey("minutos"))
    }

    @Test
    fun `texto da meta conforme a medida`() {
        assertEquals("10", MeasureFormat.target(MeasureType.REPS, 10, null, null))
        assertEquals("45 s", MeasureFormat.target(MeasureType.TIME, 10, 45, null))
        assertEquals("2,5 km", MeasureFormat.target(MeasureType.DISTANCE, 10, null, 2.5))
        assertEquals("Tempo", MeasureFormat.targetLabel(MeasureType.TIME))
    }

    @Test
    fun `segundos e distancia digitados`() {
        assertEquals(90, parseDurationSec(" 90 "))
        assertNull(parseDurationSec("0"))
        assertNull(parseDurationSec("3601"))
        assertNull(parseDurationSec("1,5"))
        assertEquals(2.5, DistanceFormat.parse("2,5")!!, 0.0)
        assertEquals(0.8, DistanceFormat.parse("0.8")!!, 0.0)
        assertNull(DistanceFormat.parse(""))
        assertNull(DistanceFormat.parse("0"))
        assertNull(DistanceFormat.parse("101"))
        assertEquals("2,5", DistanceFormat.toInput(2.5))
    }
}
