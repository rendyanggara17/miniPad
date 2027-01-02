package dev.vulcanlauncher.health

import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZeppHealthTest {
    private fun outer(toolText: String): String =
        JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", "1")
            .put(
                "result",
                JSONObject()
                    .put(
                        "content",
                        org.json.JSONArray().put(JSONObject().put("type", "text").put("text", toolText)),
                    ),
            )
            .toString()

    @Test
    fun dateRangeIsInclusiveAndRequestCarriesRequiredArguments() {
        val (start, end) = zeppDateRange(7, LocalDate.of(2027, 1, 2))
        assertEquals("2026-12-27", start)
        assertEquals("2027-01-02", end)

        val request = JSONObject(zeppMcpRequest("id-1", "getActivity", start, end))
        assertEquals("2.0", request.getString("jsonrpc"))
        assertEquals("tools/call", request.getString("method"))
        val params = request.getJSONObject("params")
        assertEquals("getActivity", params.getString("name"))
        val arguments = params.getJSONObject("arguments")
        assertEquals(start, arguments.getString("startDate"))
        assertEquals(end, arguments.getString("endDate"))
        assertEquals(false, arguments.getBoolean("needLast90Days"))
    }

    @Test
    fun extractsToolPayloadAndReportsRpcAndToolErrors() {
        val payload = """{"records":[]}"""
        assertEquals(payload, extractZeppToolText(outer(payload)))
        val rpcError =
            """{"jsonrpc":"2.0","id":"1","error":{"code":-32001,"message":"startDate and endDate are required"}}"""
        val rpcMessage = runCatching { extractZeppToolText(rpcError) }.exceptionOrNull()?.message
        assertEquals("startDate and endDate are required", rpcMessage)

        val toolError =
            outer("""{"records":[]}""").let { raw ->
                JSONObject(raw)
                    .getJSONObject("result")
                    .getJSONArray("content")
                    .getJSONObject(0)
                    .put("isError", true)
                    .put("text", "tool failed")
                    .let { content ->
                        JSONObject()
                            .put("result", JSONObject().put("content", org.json.JSONArray().put(content)))
                            .toString()
                    }
            }
        assertEquals("tool failed", runCatching { extractZeppToolText(toolError) }.exceptionOrNull()?.message)
    }

    @Test
    fun parsesActivityRecordsAveragesZonesAndSortsByDate() {
        val raw =
            outer(
                """
                {
                  "records": [
                    {"date":"2027-01-02","steps":"8,123","activeEnergy":"412 kcal","restingEnergy":"1,500 kcal",
                     "heartRateZone":{"relaxedDuration":"2hours 5minutes","lightDuration":"45minutes"}},
                    {"date":"2027-01-01","steps":{"value":"4,000"},"activeEnergy":250,
                     "restingEnergy":{"value":"1,450"},"heartRateZone":{"aerobicDuration":"30minutes"}}
                  ],
                  "statistics": {"steps":{"average":"6,061"},"activeEnergy":{"average":"331 kcal"}}
                }
                """
                    .trimIndent(),
            )
        val activity = parseActivityResponse(raw)
        assertEquals(listOf("2027-01-01", "2027-01-02"), activity.days.map { it.date })
        assertEquals("6,061", activity.averageSteps)
        assertEquals("331 kcal", activity.averageActiveEnergy)
        assertEquals("8,123", activity.days[1].stepsText)
        assertEquals("412 kcal", activity.days[1].activeEnergy)
        assertEquals("1,500 kcal", activity.days[1].restingEnergy)
        assertEquals("2hours 5minutes", activity.days[1].heartRateZones["relaxedDuration"])
        assertEquals("30minutes", activity.days[0].heartRateZones["aerobicDuration"])
        assertEquals("4,000", activity.days[0].stepsText)
    }

    @Test
    fun parsesSleepStagesVitalsAndAverages() {
        val raw =
            outer(
                """
                {
                  "records": [
                    {"date":"2027-01-01","fallAsleepTime":"2027-01-01 00:15","wakeUpTime":"2027-01-01 07:45",
                     "sleepDuration":"7hours 30minutes",
                     "stages":{"deep":{"duration":"1hours 10minutes"},"light":"3hours 40minutes",
                               "rem":{"duration":"2hours 5minutes"},"awake":{"duration":"15minutes"}},
                     "vitals":{"heartRate":"58 bpm","restingHeartRate":{"value":"52 bpm"}}}
                  ],
                  "statistics": {"duration":{"average":"7hours 30minutes"}}
                }
                """
                    .trimIndent(),
            )
        val sleep = parseSleepResponse(raw)
        assertEquals("7hours 30minutes", sleep.averageDuration)
        assertEquals(1, sleep.days.size)
        val day = sleep.days.first()
        assertEquals("2027-01-01 00:15", day.fallAsleepTime)
        assertEquals("7hours 30minutes", day.duration)
        assertEquals(listOf("deep", "light", "rem", "awake"), day.stages.map { it.name })
        assertEquals("1hours 10minutes", day.stages[0].duration)
        assertEquals("3hours 40minutes", day.stages[1].duration)
        assertEquals("58 bpm", day.heartRate)
        assertEquals("52 bpm", day.restingHeartRate)
    }

    @Test
    fun parsesHeartAverageRangeAndRestingFallbacks() {
        val raw =
            outer(
                """
                {
                  "records": [
                    {"date":"2027-01-01","heartRate":{"average":"72 bpm","range":"54-132 bpm"},
                     "sleepRestingHeartRate":{"value":"51 bpm"}},
                    {"date":"2026-12-31","heartRate":{"average":68,"min":50,"max":120},
                     "restingHeartRate":"49 bpm"}
                  ]
                }
                """
                    .trimIndent(),
            )
        val heart = parseHeartResponse(raw)
        assertEquals(listOf("2026-12-31", "2027-01-01"), heart.days.map { it.date })
        assertEquals("72 bpm", heart.days[1].average)
        assertEquals("54-132 bpm", heart.days[1].range)
        assertEquals("51 bpm", heart.days[1].restingHeartRate)
        assertEquals("68", heart.days[0].average)
        assertEquals("50-120", heart.days[0].range)
        assertEquals("49 bpm", heart.days[0].restingHeartRate)
    }

    @Test
    fun prettyFormattersAndLabels() {
        assertEquals("7h 30m", prettyDuration("7hours 30minutes"))
        assertEquals("50m (8%)", prettyDuration("50minutes (8%)"))
        assertEquals("22:30", clockTime("2027-01-01 22:30"))
        assertEquals("Relaxed", heartZoneLabel("relaxedDuration"))
        assertEquals("VO2 max", heartZoneLabel("vo2MaxDuration"))
        assertEquals("REM", sleepStageLabel("rem"))

        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("Fri, Jan 1", friendlyHealthDate("2027-01-01"))
            assertEquals("not-a-date", friendlyHealthDate("not-a-date"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun chartHelpersReadNumbersDurationsAndDays() {
        assertEquals(8123f, leadingNumber("8,123")!!, 0.01f)
        assertEquals(412f, leadingNumber("412 kcal")!!, 0.01f)
        assertEquals(72f, leadingNumber("72 bpm")!!, 0.01f)
        assertEquals(null, leadingNumber("—"))
        assertEquals(450f, durationMinutes("7hours 30minutes")!!, 0.01f)
        assertEquals(450f, durationMinutes("7h 30m")!!, 0.01f)
        assertEquals(50f, durationMinutes("50m (8%)")!!, 0.01f)
        assertEquals(null, durationMinutes("—"))
        assertEquals("2", dayOfMonthLabel("2027-01-02"))
        assertEquals("", dayOfMonthLabel("not-a-date"))
        assertEquals("", dayOfMonthLabel(""))
    }

    @Test
    fun missingAndMalformedPayloadsFailWithMessages() {
        val blank = runCatching { extractZeppToolText("") }.exceptionOrNull()
        assertTrue(blank is ZeppHealthException)
        assertTrue(blank?.message?.isNotBlank() == true)
        val missingRecords = parseActivityResponse(outer("""{"statistics":{}}"""))
        assertTrue(missingRecords.days.isEmpty())
        assertTrue(missingRecords.averageSteps.isEmpty())
    }

    @Test
    fun profileRequestHasNoDateArgumentsAndParsesBodyComposition() {
        val request = JSONObject(zeppMcpRequestWithoutArguments("p1", "getProfile"))
        val params = request.getJSONObject("params")
        assertEquals("getProfile", params.getString("name"))
        assertEquals(0, params.getJSONObject("arguments").length())

        val raw =
            outer(
                """
                {
                  "age":33,"bmi":19.2,"gender":"Male","height":"160 cm","weight":"49.05",
                  "lastBodyMeasurement":{
                    "bmi":19.2,"bodyFatPercentage":"11%","boneMass":"2.07","date":"2027-01-02",
                    "dayOfWeek":"Saturday","height":"160 cm","leanBodyMass":"43.89","moisture":"61%",
                    "muscle":"41.82","proteinRate":"24%","visceralFat":2,"weight":"49.05"
                  }
                }
                """
                    .trimIndent(),
            )
        val body = parseProfileResponse(raw)
        assertTrue(body.hasData)
        assertTrue(body.hasMeasurement)
        assertEquals("2027-01-02", body.date)
        assertEquals("Saturday", body.dayOfWeek)
        assertEquals("33", body.age)
        assertEquals("Male", body.gender)
        assertEquals("160 cm", body.height)
        assertEquals("49.05", body.weight)
        assertEquals("19.2", body.bmi)
        assertEquals("11%", body.bodyFatPercentage)
        assertEquals("43.89", body.leanBodyMass)
        assertEquals("41.82", body.muscle)
        assertEquals("2.07", body.boneMass)
        assertEquals("61%", body.moisture)
        assertEquals("24%", body.proteinRate)
        assertEquals("2", body.visceralFat)

        val topOnly = parseProfileResponse(outer("""{"age":30,"weight":"55","height":"170 cm"}"""))
        assertEquals("55", topOnly.weight)
        assertEquals("170 cm", topOnly.height)
        assertEquals("", topOnly.date)
        assertTrue(topOnly.hasData)
        assertEquals(false, topOnly.hasMeasurement)
    }

    @Test
    fun weightDisplayAddsKgOnlyWhenMissing() {
        assertEquals("49.05 kg", weightDisplay("49.05"))
        assertEquals("49.05 kg", weightDisplay(" 49.05 "))
        assertEquals("49.05 kg", weightDisplay("49.05 kg"))
        assertEquals("11%", weightDisplay("11%"))
        assertEquals("", weightDisplay("  "))
    }

    @Test
    fun healthWidgetMetricsUseRealValuesInCompactOrder() {
        assertEquals(emptyList<WidgetMetric>(), healthWidgetMetrics(null))
        val snapshot =
            ZeppHealthSnapshot(
                activity =
                    ActivitySummary(
                        days = listOf(ActivityDay("2027-01-02", "8,000", "300 kcal", "", emptyMap())),
                        averageSteps = "6,061",
                        averageActiveEnergy = "331 kcal",
                    ),
                sleep =
                    SleepSummary(
                        days = listOf(SleepDay("2027-01-02", "", "", "7hours 30minutes", emptyList(), "", "")),
                        averageDuration = "7hours 30minutes",
                    ),
                heart = HeartSummary(days = listOf(HeartDay("2027-01-02", "70 bpm", "", "58 bpm"))),
                body = BodySummary(weight = "49.05"),
            )
        val metrics = healthWidgetMetrics(snapshot)
        assertEquals(listOf("steps", "sleep", "heart", "weight", "energy"), metrics.map { it.kind })
        assertEquals("6,061", metrics[0].value)
        assertEquals("7h 30m", metrics[1].value)
        assertEquals("58 bpm", metrics[2].value)
        assertEquals("49.05 kg", metrics[3].value)
        assertEquals("331 kcal", metrics[4].value)

        val withUnit =
            healthWidgetMetrics(
                ZeppHealthSnapshot(
                    activity =
                        ActivitySummary(
                            days = listOf(ActivityDay("2027-01-02", "1833 steps", "", "", emptyMap())),
                            averageSteps = "1833 steps",
                            averageActiveEnergy = "29 kcal",
                        ),
                ),
            )
        assertEquals("1833", withUnit.first { it.kind == "steps" }.value)
    }

    @Test
    fun healthWidgetSpecAdaptsToNarrowAndWideCells() {
        val narrow = healthWidgetSpec(98f, 166f, 5)
        assertEquals(1, narrow.columns)
        assertEquals(5, narrow.visibleCount)
        assertTrue(narrow.showTitle)
        assertEquals(false, narrow.showSubtitle)
        assertEquals(36f, narrow.headerHeightDp)

        val wide = healthWidgetSpec(238f, 198f, 5)
        assertEquals(2, wide.columns)
        assertEquals(5, wide.visibleCount)
        assertTrue(wide.showTitle && wide.showSubtitle)
        assertEquals(40f, wide.headerHeightDp)

        val short = healthWidgetSpec(238f, 54f, 5)
        assertEquals(2, short.columns)
        assertEquals(2, short.visibleCount)
        assertEquals(0, healthWidgetSpec(98f, 166f, 0).visibleCount)
    }

    @Test
    fun healthItemIsBlockNotAction() {
        val item = dev.vulcanlauncher.model.Item(0, 0, 0, 1, 2, action = "health")
        assertTrue(item.isHealth && item.isBlock)
        assertTrue(!item.isAction && !item.isApp && !item.isWidget)
    }
}
