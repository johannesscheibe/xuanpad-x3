package de.lokal.plus;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.ProviderInfo;
import android.content.pm.Signature;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowPackageManager;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class StorageTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test public void interruptedWriteAndLastBackupSurviveReopening() {
        Context context = RuntimeEnvironment.getApplication();
        Keystone start = new Keystone("32,702;1248,702;41,24;1239,24");
        Keystone changed = start.move(0, 1, 0, false);
        KeystoneDevice device = new KeystoneDevice(context.getSharedPreferences("geometry", Context.MODE_PRIVATE),
                context.getPackageManager());
        assertTrue(device.begin(start));
        assertTrue(device.finish(start));
        assertTrue(device.begin(changed));
        KeystoneDevice reopened = new KeystoneDevice(context.getSharedPreferences("geometry", Context.MODE_PRIVATE),
                context.getPackageManager());
        assertTrue(reopened.pending());
        assertEquals(changed.encode(), reopened.backup().encode());
        assertTrue(reopened.finish(null));
        assertFalse(reopened.pending());
        assertEquals(start.encode(), reopened.backup().encode());
    }

    @Test public void exportRetainsBothReportsAndShowsTheirPaths() throws Exception {
        String[] reports = {"Lautstärke · 4\n", "Quelle · HDMI\n"};
        for (String report : reports) {
            String result = Diagnostics.writeReport(folder.getRoot(), report);
            File target = new File(result.substring(result.lastIndexOf('\n') + 1));
            assertEquals(folder.getRoot(), target.getParentFile());
            assertTrue(target.getName().startsWith("X3-Diagnose-"));
            assertArrayEquals(report.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(target.toPath()));
        }
        assertEquals(2, folder.getRoot().list().length);
    }

    @Test public void onlyPlusProvidesPackageToInstaller() {
        Context context = RuntimeEnvironment.getApplication();
        ProviderInfo provider = context.getPackageManager().resolveContentProvider("de.lokal.plus.update", 0);
        if ("de.lokal.x3preview".equals(context.getPackageName())) {
            assertNull(provider);
        } else {
            assertNotNull(provider);
            assertFalse(provider.exported);
            assertTrue(provider.grantUriPermissions);
            assertEquals(UpdateProvider.class.getName(), provider.name);
        }
    }

    @Test public void updateRequiresNewerVersionAndSameAppAndSigner() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ShadowPackageManager manager = Shadow.extract(context.getPackageManager());
        PackageInfo installed = manager.getInternalMutablePackageInfo(context.getPackageName());
        installed.signatures = new Signature[]{new Signature(new byte[]{1, 2})};
        File file = folder.newFile(UsbUpdate.FILE_NAME);
        PackageInfo candidate = new PackageInfo();
        candidate.packageName = installed.packageName;
        candidate.signatures = installed.signatures.clone();
        candidate.setLongVersionCode(installed.getLongVersionCode() + 1);
        manager.setPackageArchiveInfo(file.getPath(), candidate);
        UsbUpdate.verify(context, file);
        candidate.setLongVersionCode(installed.getLongVersionCode());
        assertThrows(UsbUpdate.Rejected.class, () -> UsbUpdate.verify(context, file));
        candidate.setLongVersionCode(installed.getLongVersionCode() - 1);
        assertThrows(UsbUpdate.Rejected.class, () -> UsbUpdate.verify(context, file));
        candidate.setLongVersionCode(installed.getLongVersionCode() + 1);
        candidate.packageName = "de.lokal.other";
        assertThrows(UsbUpdate.Rejected.class, () -> UsbUpdate.verify(context, file));
        candidate.packageName = installed.packageName;
        candidate.signatures = new Signature[]{new Signature(new byte[]{3, 4})};
        assertThrows(UsbUpdate.Rejected.class, () -> UsbUpdate.verify(context, file));
        candidate.signatures = null;
        assertThrows(UsbUpdate.Rejected.class, () -> UsbUpdate.verify(context, file));
    }
}
