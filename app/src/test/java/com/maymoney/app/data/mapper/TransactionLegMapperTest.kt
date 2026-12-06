package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ردیف‌های سند مرکب باید از JSON خام بیرون بیایند و بازسازی‌شان از نظر محتوا بی‌اتلاف باشد. */
class TransactionLegMapperTest {

    private fun obj(json: String) = LegacyJson.parseToJsonElement(json).jsonObject

    @Test
    fun compoundLegsMoveToTheirOwnRowsAndRebuildLosslessly() {
        val source = obj(
            """{"id":77,"documentNumber":"12","amount":3000000,"date":"1404/05/01","type":"expense","isCompound":true,
               "compoundSources":[{"id":"src-1-0.5","account":"خرید روزانه و سوپرمارکت","amount":1000000,"description":"برگشت وجه"},
                                  {"account":"رستوران و فست‌فود","id":2,"amount":2000000.5,"tag":{"x":1}}],
               "compoundDestinations":[{"id":"dst-1","account":"بانک ملی","amount":3000000}]}""",
        )
        val model = TransactionJsonMapper.fromJson(source, 3)
        val entity = model.toEntity()
        assertNull(entity.compoundSourcesJson)
        assertNull(entity.compoundDestinationsJson)
        assertEquals(2, entity.compoundSourcesLegCount)
        assertEquals(1, entity.compoundDestinationsLegCount)

        val legs = model.toLegEntities(42)
        assertEquals(3, legs.size)
        assertTrue(legs.all { it.transactionId == 42L })
        assertEquals(listOf("source", "source", "destination"), legs.map { it.side })
        assertEquals(listOf(0, 1, 0), legs.map { it.position })
        assertEquals("بانک ملی", legs[2].account)
        assertEquals(1000000L, legs[0].amount)
        assertEquals(true, legs[1].jsIdIsNumber)
        assertNull(legs[1].amount)
        assertEquals("""{"amount":2000000.5,"tag":{"x":1}}""", legs[1].extraJson)

        val rebuilt = entity.copy(rowId = 42).toDomain(legs.reversed())
        assertEquals(source, TransactionJsonMapper.toJson(rebuilt))
    }

    @Test
    fun arraysThatCannotBeSplitStayAsRawJsonAndEmptyArraysSurvive() {
        val source = obj("""{"id":1,"compoundSources":[{"account":"a"},null],"compoundDestinations":[]}""")
        val model = TransactionJsonMapper.fromJson(source, 0)
        val entity = model.toEntity()
        assertEquals("""[{"account":"a"},null]""", entity.compoundSourcesJson)
        assertNull(entity.compoundSourcesLegCount)
        assertNull(entity.compoundDestinationsJson)
        assertEquals(0, entity.compoundDestinationsLegCount)
        assertTrue(model.toLegEntities(1).isEmpty())
        assertEquals(source, TransactionJsonMapper.toJson(entity.toDomain(emptyList())))
    }

    @Test
    fun objectShapedLegsValueIsNotSplit() {
        val source = obj("""{"id":2,"compoundSources":{"account":"a"}}""")
        val entity = TransactionJsonMapper.fromJson(source, 0).toEntity()
        assertEquals("""{"account":"a"}""", entity.compoundSourcesJson)
        assertNull(entity.compoundSourcesLegCount)
        assertEquals(source, TransactionJsonMapper.toJson(entity.toDomain()))
        assertEquals(TransactionLegEntity.SIDE_SOURCE, "source")
    }
}
