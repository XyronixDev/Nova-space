package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.Formatters
import com.example.data.local.PreferencesStore
import com.example.engine.ApkInspectorEngine
import com.example.engine.DeviceInfoHelper
import com.example.engine.GameCompatibilityEngine
import com.example.engine.GoogleServicesCompatLayer
import com.example.engine.KeystoreVaultManager
import com.example.engine.PackageDiscoveryEngine
import com.example.engine.ResourceOptimizationEngine
import com.example.engine.VirtualStorageManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexusSpaceEnginesTest {

    @Test
    fun appNameMatchesCloneXPro() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("CloneX Pro", context.getString(R.string.app_name))
    }

    @Test
    fun virtualStorageCreatesStrictlyIsolatedSandboxes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = VirtualStorageManager(context)

        val spaceA = storage.createInstanceSandbox("instance-alpha")
        val spaceB = storage.createInstanceSandbox("instance-beta")

        assertNotEquals(spaceA.absolutePath, spaceB.absolutePath)
        assertTrue(File(spaceA, "data").isDirectory)
        assertTrue(File(spaceA, "obb_staging").isDirectory)

        storage.writeManifestFile(spaceA, """{"id":"instance-alpha"}""")
        assertEquals("""{"id":"instance-alpha"}""", storage.readManifestFile(spaceA))
        assertEquals(null, storage.readManifestFile(spaceB))

        assertTrue(storage.calculateDirectoryBytes(spaceA.absolutePath) > 0L)
        assertTrue(storage.deleteInstanceSandbox("instance-alpha"))
        assertFalse(spaceA.exists())
        assertTrue(spaceB.exists())
        storage.deleteInstanceSandbox("instance-beta")
    }

    @Test
    fun apkInspectorValidatesObbAndUnityIl2CppEntriesAndSha256() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inspector = ApkInspectorEngine(context)

        val emptyFile = File(context.cacheDir, "empty.obb").apply { writeBytes(ByteArray(0)) }
        assertEquals("INVALID", inspector.inspectLocalFile(emptyFile, "empty.obb").validationStatus)

        val validObb = File(context.cacheDir, "main.2019115830.com.dts.freefireth.obb")
        ZipOutputStream(FileOutputStream(validObb)).use { zos ->
            zos.putNextEntry(ZipEntry("assets/content.bin"))
            zos.write("nexus-obb-data".toByteArray())
            zos.closeEntry()
        }
        val obbRes = inspector.inspectLocalFile(validObb, validObb.name)
        assertEquals("OBB_MAIN", obbRes.assetType)
        assertEquals("com.dts.freefireth", obbRes.packageName)
        assertEquals(2019115830L, obbRes.versionCode)
        assertEquals("VALID", obbRes.validationStatus)

        val fakeApk = File(context.cacheDir, "sample_game.apk")
        ZipOutputStream(FileOutputStream(fakeApk)).use { zos ->
            zos.putNextEntry(ZipEntry("lib/arm64-v8a/libil2cpp.so"))
            zos.write(byteArrayOf(0x7F, 0x45, 0x4C, 0x46))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("assets/bin/Data/Managed/Metadata/global-metadata.dat"))
            zos.write(byteArrayOf(0x01, 0x02, 0x03))
            zos.closeEntry()
        }
        val apkRes = inspector.inspectLocalFile(fakeApk, fakeApk.name)
        assertEquals("APK", apkRes.assetType)
        assertTrue(apkRes.hasUnityEngine)
        assertTrue(apkRes.hasIl2CppMetadata)
        assertTrue(apkRes.detectedAbis.contains("arm64-v8a"))

        val hash1 = inspector.computeSha256(validObb)
        val hash2 = inspector.computeSha256(validObb)
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
    }

    @Test
    fun googleServicesAndGameCompatibilityReportHonestMissingState() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gms = GoogleServicesCompatLayer(context)
        val gmsReport = gms.inspect()
        assertFalse(gmsReport.playServices.installed)

        val pkgDiscovery = PackageDiscoveryEngine(context)
        val storage = VirtualStorageManager(context)
        val resource = ResourceOptimizationEngine(context)
        val gameEngine = GameCompatibilityEngine(pkgDiscovery, gms, resource, storage)

        val report = gameEngine.evaluateTarget(gameEngine.primaryTargets.first(), emptyList())
        assertEquals("com.dts.freefireth", report.targetPackage)
        assertFalse(report.hostInstalled)
        assertEquals("UNAVAILABLE", report.gmsStatus)
    }

    @Test
    fun keystoreVaultAndResourceEngineAndFormattersBehaveSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vault = KeystoreVaultManager()
        val sample = """{"workspace":"test"}"""
        val sealed = vault.seal(sample, encryptEnabled = false)
        assertFalse(sealed.encryptedWithKeystore)
        assertEquals(sample, vault.unseal(sealed.encoded))

        val storage = VirtualStorageManager(context)
        val resource = ResourceOptimizationEngine(context)
        val tempCache = File(context.cacheDir, "temp_blob.bin").apply { writeBytes(ByteArray(2048)) }
        assertTrue(tempCache.exists())
        val freed = resource.reclaimAppCache()
        assertTrue(freed >= 2048L)
        val snapshot = resource.captureSnapshot(storage.workspaceRoot)
        assertTrue(snapshot.jvmHeapMaxBytes > 0L)

        assertEquals("0 B", Formatters.formatBytes(0L))
        assertEquals("1 KB", Formatters.formatBytes(1024L))
        assertEquals(0.5f, Formatters.percent(50L, 100L), 0.001f)
        assertEquals("0f", Formatters.percent(10L, 0L).toInt().toString() + "f")
        assertEquals("Not verified", Formatters.shortHash(""))
    }

    @Test
    fun deviceInfoHelperReturnsRealNonEmptySpecs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = DeviceInfoHelper(context)
        val specs = helper.collectSpecs(resources = null, capabilities = null)
        assertTrue(specs.size >= 10)
        assertTrue(specs.any { it.label == "Android Version" && it.value.contains("API") })
        assertTrue(specs.any { it.label == "Keystore AES-256" })
    }

    @Test
    fun preferencesStoreHashesAndVerifiesSecretPinWithSalt() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PreferencesStore(context)
        runBlocking {
            store.setSecretPin("4826")
            val prefs = store.preferencesFlow.first()
            assertTrue(prefs.hasSecretPin)
            assertNotEquals("4826", prefs.secretPinHash)
            assertTrue(prefs.secretPinSalt.isNotBlank())
            assertTrue(store.verifyPin("4826", prefs))
            assertFalse(store.verifyPin("0000", prefs))
        }
    }
}
