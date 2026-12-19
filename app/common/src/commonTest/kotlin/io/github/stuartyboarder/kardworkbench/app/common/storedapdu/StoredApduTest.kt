package io.github.stuartyboarder.kardworkbench.app.common.storedapdu

class StoredApduTest {
//    @Test
//    fun `loads stored apdus from a json file`() {
//        // given
//        val file = Files.createTempFile("kardreader-apdus", ".json").toFile()
//        file.writeText(
//            """
//            [
//              {
//                "name": "A",
//                "cla": "00",
//                "ins": "A4",
//                "p1": "00",
//                "p2": "00",
//                "data": "3F00"
//              }
//            ]
//            """.trimIndent(),
//        )
//
//        // when
//        val result =
//            try {
//                file.readStoredApduList()
//            } finally {
//                file.delete()
//            }
//
//        // then
//        result shouldBe
//            ReadStoredApduListResult.Success(
//                listOf(
//                    StoredApdu(
//                        name = "A",
//                        cla = "00",
//                        ins = "A4",
//                        p1 = "00",
//                        p2 = "00",
//                        data = "3F00",
//                    ),
//                ),
//            )
//    }
//
//    @Test
//    fun `returns no stored apdus when the file does not exist`() {
//        // given
//        val missing = File("definitely-not-here-${System.nanoTime()}.json")
//
//        // expect
//        missing.readStoredApduList() shouldBe ReadStoredApduListResult.Success(emptyList())
//    }
//
//    @Test
//    fun `returns a failure when the file is empty`() {
//        // given
//        val file = Files.createTempFile("kardreader-apdus", ".json").toFile()
//        file.writeText("")
//
//        // when
//        val result =
//            try {
//                file.readStoredApduList()
//            } finally {
//                file.delete()
//            }
//
//        // then
//        result.shouldBeFailure()
//    }
//
//    @ParameterizedTest(name = "returns a failure for {0}")
//    @MethodSource("invalidStoredApduFiles")
//    fun `returns a failure when stored apdu json is invalid`(
//        description: String,
//        json: String,
//    ) {
//        // given
//        val file = Files.createTempFile("kardreader-apdus", ".json").toFile()
//        file.writeText(json)
//
//        // when
//        val result =
//            try {
//                file.readStoredApduList()
//            } finally {
//                file.delete()
//            }
//
//        // then
//        result.shouldBeFailure()
//    }
//
//    @Test
//    fun `preserves lc and le fields when present`() {
//        // given
//        val file = Files.createTempFile("kardreader-apdus", ".json").toFile()
//        file.writeText(
//            """
//            [
//              {
//                "name": "VERIFY",
//                "cla": "90",
//                "ins": "18",
//                "p1": "00",
//                "p2": "00",
//                "lc": "10",
//                "data": "4954534F",
//                "le": "00"
//              }
//            ]
//            """.trimIndent(),
//        )
//
//        // when
//        val result =
//            try {
//                file.readStoredApduList()
//            } finally {
//                file.delete()
//            }
//
//        // then
//        result shouldBe
//            ReadStoredApduListResult.Success(
//                listOf(
//                    StoredApdu(
//                        name = "VERIFY",
//                        cla = "90",
//                        ins = "18",
//                        p1 = "00",
//                        p2 = "00",
//                        lc = "10",
//                        data = "4954534F",
//                        le = "00",
//                    ),
//                ),
//            )
//    }
//
//    private fun ReadStoredApduListResult.shouldBeFailure() {
//        val failure = this as? ReadStoredApduListResult.Failure
//        failure.shouldNotBeNull()
//        failure.error.isNotBlank() shouldBe true
//    }
//
//    companion object {
//        @JvmStatic
//        fun invalidStoredApduFiles(): Stream<Arguments> =
//            Stream.of(
//                Arguments.of("malformed JSON", """["""),
//                Arguments.of(
//                    "a wrong field type",
//                    """
//                    [
//                      {
//                        "name": "A",
//                        "cla": 0,
//                        "ins": "A4",
//                        "p1": "00",
//                        "p2": "00"
//                      }
//                    ]
//                    """.trimIndent(),
//                ),
//                Arguments.of(
//                    "a missing required field",
//                    """
//                    [
//                      {
//                        "name": "A",
//                        "cla": "00",
//                        "ins": "A4",
//                        "p1": "00"
//                      }
//                    ]
//                    """.trimIndent(),
//                ),
//            )
//    }
}
