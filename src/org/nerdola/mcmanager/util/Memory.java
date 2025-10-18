package org.nerdola.mcmanager.util;

/**
 * Provides common JVM memory and performance tuning flags.
 * <p>
 * These constants can be used when launching a Java process
 * (e.g., a Minecraft client or server) to control memory 
 * allocation and JVM behavior.
 */
public class Memory {

    /** Sets the initial heap size to 512 MB. */
    public static final String XMS_512M = "-Xms512M";

    /** Sets the maximum heap size to 2 GB. */
    public static final String XMX_2G   = "-Xmx2G";

    /** Sets the initial size of the young generation to 256 MB. */
    public static final String NEW_SIZE_256M   = "-XX:NewSize=256M";

    /** Sets the maximum size of the young generation to 512 MB. */
    public static final String MAX_NEW_SIZE_512M = "-XX:MaxNewSize=512M";

    /** Sets the thread stack size to 1 MB. */
    public static final String XSS_1M = "-Xss1M";

    /** Sets the initial Metaspace size to 128 MB. */
    public static final String METASPACE_SIZE_128M = "-XX:MetaspaceSize=128M";

    /** Sets the maximum Metaspace size to 512 MB. */
    public static final String MAX_METASPACE_SIZE_512M = "-XX:MaxMetaspaceSize=512M";

    /** Sets the initial code cache size to 32 MB. */
    public static final String INITIAL_CODE_CACHE_32M = "-XX:InitialCodeCacheSize=32M";

    /** Sets the reserved code cache size to 256 MB. */
    public static final String RESERVED_CODE_CACHE_256M = "-XX:ReservedCodeCacheSize=256M";

    /** Enables Native Memory Tracking with summary output. */
    public static final String NATIVE_MEMORY_TRACKING = "-XX:NativeMemoryTracking=summary";
}
