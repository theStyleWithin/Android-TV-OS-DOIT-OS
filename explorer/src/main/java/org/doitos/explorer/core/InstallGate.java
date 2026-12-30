// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipFile;

/**
 * The rule for app packages: nothing installs unless the account is shown to be an adult's.
 *
 * <p>DOIT OS has no way yet to show that, so every account is {@link Account#UNKNOWN}. This app
 * also holds no install permission and has no install code. It does not hand a package to another
 * app, because Android's installer would be one tap away. This is not a security boundary: the
 * OS has to enforce the rule for every app, and that work is planned.
 */
public final class InstallGate {
    public enum Account { ADULT, CHILD, UNKNOWN }

    private static final List<String> PACKAGE_EXTENSIONS =
            Arrays.asList("apk", "apks", "apkm", "xapk", "apex", "capex");

    private InstallGate() {}

    public static Account currentAccount() {
        return Account.UNKNOWN;
    }

    public static boolean mayInstall(Account account) {
        return account == Account.ADULT;
    }

    public static boolean hasPackageName(String name) {
        return PACKAGE_EXTENSIONS.contains(Listing.extensionOf(name.trim()));
    }

    /**
     * True for a package by name, by content when it has been renamed, or for a zip that holds
     * one. A file that starts like a zip but cannot be read, one too large to check, or a file
     * that cannot be read at all, is treated as a package. A zip inside a zip is not opened.
     */
    public static boolean isPackage(File file) {
        if (hasPackageName(file.getName())) return true;
        if (!file.isFile()) return false;
        try (InputStream in = Files.newInputStream(file.toPath())) {
            if (in.read() != 'P' || in.read() != 'K') return false;
        } catch (IOException e) {
            return true;
        }
        try (ZipFile zip = new ZipFile(file)) {
            if (zip.size() > Zips.MAX_ENTRIES) return true;
            if (zip.getEntry("AndroidManifest.xml") != null) return true;
            return zip.stream().anyMatch(e -> !e.isDirectory() && hasPackageName(e.getName()));
        } catch (IOException | RuntimeException e) {
            return true;
        }
    }
}
