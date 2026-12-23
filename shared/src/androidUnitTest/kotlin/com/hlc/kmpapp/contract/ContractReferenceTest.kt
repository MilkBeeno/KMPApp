package com.hlc.kmpapp.contract

import com.hlc.kmpapp.testing.Verifies
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class ContractReferenceTest {
    @Test
    @Verifies("REQ-APP-CONTRACT-CI/AC2")
    fun repositoryUsesKotlinContractsWithoutLegacyDependenciesOrAdapterSchemas() {
        val root = File(requireNotNull(System.getProperty("kmpapp.repositoryRoot")))
        for (path in listOf("contract/package.json", "contract/tsconfig.json", "contract/.npmrc")) {
            assertFalse(File(root, path).exists(), path)
        }
        assertFalse(File(root, "contract/src").walkTopDown().any { it.isFile && it.extension in listOf("ts", "tsx") })
        for (name in listOf("AuthApi", "AccountApi")) {
            val source = File(root, "shared/src/commonMain/kotlin/com/hlc/kmpapp/auth/data/$name.kt").readText()
            assertFalse("\"/api/" in source, "$name must use the endpoint registry")
            assertFalse("@Serializable" in source, "$name must use the shared wire models")
        }
        val workflow = File(root, ".github/workflows/build.yml").readText()
        assertTrue(":shared:contractTest" in workflow)
        assertTrue("KMPApp-contract-reference" in workflow)
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-CI/AC1")
    fun generatesReferenceFromTheSameDefinitionsUsedByTheClient() {
        val output = File(requireNotNull(System.getProperty("kmpapp.contractReference")))
        output.parentFile?.mkdirs()
        output.writeText(ContractReference.render())
        assertTrue(output.readText().contains("account.changePassword"))
    }
}
