package com.kitreturnlog.app

import org.junit.Assert.assertEquals
import org.junit.Test

class HandoverCsvTest {
    @Test
    fun `writes one row per item and keeps quotes commas and line breaks in their cells`() {
        val record = Handover(
            id = "handover-1",
            title = "Camera, stand",
            notes = "Packed \"A\"\nChecked",
            createdAt = 0,
            items = listOf(GearItem("Trépied", ItemStatus.RETURNED), GearItem("Lens", ItemStatus.MISSING)),
        )

        assertEquals(
            HEADER +
                "\"Camera, stand\",\"1970-01-01T00:00:00Z\",\"Packed \"\"A\"\"\nChecked\",\"Trépied\",\"Returned\"\r\n" +
                "\"Camera, stand\",\"1970-01-01T00:00:00Z\",\"Packed \"\"A\"\"\nChecked\",\"Lens\",\"Missing\"\r\n",
            exportCsv(record),
        )
    }

    @Test
    fun `prefixes spreadsheet formulas in every user-entered column`() {
        val record = Handover(
            id = "handover-2",
            title = "=1+1",
            notes = "   @SUM(1)",
            createdAt = 0,
            items = listOf(GearItem("\t+1"), GearItem("＄ intact"), GearItem("＝2+3")),
        )

        assertEquals(
            HEADER +
                "\"'=1+1\",\"1970-01-01T00:00:00Z\",\"'   @SUM(1)\",\"'\t+1\",\"Pending\"\r\n" +
                "\"'=1+1\",\"1970-01-01T00:00:00Z\",\"'   @SUM(1)\",\"＄ intact\",\"Pending\"\r\n" +
                "\"'=1+1\",\"1970-01-01T00:00:00Z\",\"'   @SUM(1)\",\"'＝2+3\",\"Pending\"\r\n",
            exportCsv(record),
        )
    }

    @Test
    fun `retains handover metadata when there are no items`() {
        val record = Handover("empty", "Case", "", 0, emptyList())
        assertEquals(HEADER + "\"Case\",\"1970-01-01T00:00:00Z\",\"\",\"\",\"\"\r\n", exportCsv(record))
    }

    private companion object {
        const val HEADER = "\"Handover\",\"Created at (UTC)\",\"Notes\",\"Item\",\"Status\"\r\n"
    }
}
