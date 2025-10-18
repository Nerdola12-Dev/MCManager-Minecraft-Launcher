package org.nerdola.mcmanager.util;

import java.io.File;

/**
 * Provides system-dependent paths for commonly used directories.
 * <p>
 * Useful for locating application data, user directories, 
 * and the Minecraft installation folder.
 */
public class MCManagerPaths {

    /** Path to the user's home directory. */
    public static final String HOME = System.getProperty("user.home");

    /** Path to the roaming AppData directory (Windows only). */
    public static final String ROAMING = HOME + File.separator + "AppData" + File.separator + "Roaming";

    /** Path to the local AppData directory (Windows only). */
    public static final String LOCAL_APPDATA = HOME + File.separator + "AppData" + File.separator + "Local";

    /** Path to the desktop directory. */
    public static final String DESKTOP = HOME + File.separator + "Desktop";

    /** Path to the documents directory. */
    public static final String DOCUMENTS = HOME + File.separator + "Documents";

    /** Path to the downloads directory. */
    public static final String DOWNLOADS = HOME + File.separator + "Downloads";

    /** Path to the system temporary directory. */
    public static final String TEMP = System.getProperty("java.io.tmpdir");

    /** Path to the current working directory. */
    public static final String CURRENT_DIR = System.getProperty("user.dir");

    /** Default Minecraft installation directory. */
    public static final String MINECRAFT = ROAMING + File.separator + ".minecraft";

    /**
     * Builds a custom path inside the user's home directory.
     *
     * @param folderName the name of the folder inside the home directory
     * @return the absolute path as a {@code String}
     */
    public static String getCustomInHome(String folderName) {
        return HOME + File.separator + folderName;
    }

    /**
     * Joins multiple path segments into a single path string.
     *
     * @param parts path elements to be joined
     * @return a platform-independent path string
     */
    public static String join(String... parts) {
        return String.join(File.separator, parts);
    }
}
