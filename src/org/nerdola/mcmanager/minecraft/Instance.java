package org.nerdola.mcmanager.minecraft;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.nerdola.mcmanager.util.MCLogger;

import com.google.gson.Gson;

/**
 * Represents a Minecraft instance (installation).
 * <p>
 * Handles folder creation, version metadata download, libraries,
 * assets, and client JAR retrieval to replicate the official launcher behavior.
 */
public class Instance {

    private String path;
    private String name;
    private String version;
    
    /**
     * Creates a new instance with a given base path and name.
     *
     * @param path the base directory where the instance will be created
     * @param name the instance name
     */
    public Instance(String path, String name) {
        this.name = name;
        this.path = path + "\\" + name;
    }

    /**
     * Creates the folder for this instance if it does not already exist.
     */
    public void create() {
        File folder = new File(this.path);
        if (!folder.exists()) {
            folder.mkdirs();
            MCLogger.info("Created instance folder: " + this.path);
        } else {
            MCLogger.info("Instance folder already exists: " + this.path);
        }
    }

    /**
     * Fetches version metadata from Mojang's official version manifest.
     *
     * @param version the target Minecraft version (e.g., "1.20.1")
     * @return a map representing the version JSON, or {@code null} if not found
     */
    private Map<String, Object> getVersionDataOnline(String version) {
        try {
            Gson gson = new Gson();

            // 1. Baixar manifesto principal
            URL manifestUrl = new URL("https://launchermeta.mojang.com/mc/game/version_manifest.json");
            Map<String, Object> manifest = gson.fromJson(
                    new InputStreamReader(manifestUrl.openStream(), StandardCharsets.UTF_8),
                    Map.class
            );

            List<Map<String, Object>> versions = (List<Map<String, Object>>) manifest.get("versions");

            // 2. Procurar versão pedida
            for (Map<String, Object> v : versions) {
                if (v.get("id").equals(version)) {
                    String versionUrl = (String) v.get("url");

                    // 3. Baixar JSON da versão
                    URL versionJsonUrl = new URL(versionUrl);
                    return gson.fromJson(
                            new InputStreamReader(versionJsonUrl.openStream(), StandardCharsets.UTF_8),
                            Map.class
                    );
                }
            }

            MCLogger.error("Version not found in manifest: " + version);

        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Saves the given version JSON data to disk in the official format.
     *
     * @param version the version ID
     * @param data the version metadata as a map
     */
    private void saveVersionJson(String version, Map<String, Object> data) {
        try {
            Gson gson = new Gson();
            File jsonFile = new File(this.path + "\\versions\\" + version + "\\" + version + ".json");
            jsonFile.getParentFile().mkdirs();

            try (FileOutputStream out = new FileOutputStream(jsonFile)) {
                String jsonStr = gson.toJson(data);
                out.write(jsonStr.getBytes(StandardCharsets.UTF_8));
            }

            MCLogger.info("Saved version JSON: " + jsonFile.getPath());
        } catch (IOException e) {
            MCLogger.error("Failed to save version JSON for " + version);
            e.printStackTrace();
        }
    }

    /**
     * Downloads all necessary files for the specified Minecraft version:
     * <ul>
     *   <li>version JSON</li>
     *   <li>libraries</li>
     *   <li>asset index and objects</li>
     *   <li>client JAR</li>
     * </ul>
     *
     * @param version the target version ID
     */
    public void download(String version) {
        MCLogger.info("Starting download of version " + version);
        this.version = version;
        
        // 1. Baixar JSON da versão diretamente da Mojang
        Map<String, Object> data = getVersionDataOnline(version);
        if (data == null) {
            MCLogger.error("Could not fetch version data for " + version);
            return;
        }

        // 2. Salvar JSON da versão em disco
        saveVersionJson(version, data);

        // 3. Baixar libraries
        List<Map<String, Object>> libs = (List<Map<String, Object>>) data.get("libraries");
        if (libs != null) {
            for (Map<String, Object> lib : libs) {
                Map<String, Object> downloads = (Map<String, Object>) lib.get("downloads");
                if (downloads != null && downloads.containsKey("artifact")) {
                    Map<String, Object> artifact = (Map<String, Object>) downloads.get("artifact");
                    String url = (String) artifact.get("url");
                    String pathRelativo = (String) artifact.get("path");
                    File file = new File(this.path + "\\libraries\\" + pathRelativo);

                    file.getParentFile().mkdirs();
                    if (!file.exists()) {
                        downloadFile(url, file);
                    } else {
                        MCLogger.info("Library already exists: " + pathRelativo);
                    }
                }
            }
        }

        // 4. Baixar asset index + objects
        Map<String, Object> assetIndexInfo = (Map<String, Object>) data.get("assetIndex");
        if (assetIndexInfo != null) {
            String indexUrl = (String) assetIndexInfo.get("url");
            String id = (String) assetIndexInfo.get("id");

            File indexFile = new File(this.path + "\\assets\\indexes\\" + id + ".json");
            indexFile.getParentFile().mkdirs();

            if (!indexFile.exists()) {
                downloadFile(indexUrl, indexFile);
            } else {
                MCLogger.info("Asset index already exists: " + indexFile.getPath());
            }

            // Carregar o assetIndex.json
            try (InputStreamReader reader = new InputStreamReader(new FileInputStream(indexFile), StandardCharsets.UTF_8)) {
                Map<String, Object> assetIndexData = new Gson().fromJson(reader, Map.class);
                Map<String, Object> objects = (Map<String, Object>) assetIndexData.get("objects");

                for (Map.Entry<String, Object> entry : objects.entrySet()) {
                    Map<String, String> obj = (Map<String, String>) entry.getValue();
                    String hash = obj.get("hash");
                    String url = "https://resources.download.minecraft.net/" + hash.substring(0, 2) + "/" + hash;
                    File file = new File(this.path + "\\assets\\objects\\" + hash.substring(0, 2) + "\\" + hash);

                    file.getParentFile().mkdirs();
                    if (!file.exists()) {
                        downloadFile(url, file);
                    } else {
                        MCLogger.info("Asset already exists: " + hash);
                    }
                }
            } catch (IOException e) {
                MCLogger.error("Failed to read asset index: " + indexFile.getPath());
                e.printStackTrace();
            }
        }

        // 5. Baixar o client.jar da versão
        Map<String, Object> downloads = (Map<String, Object>) data.get("downloads");
        if (downloads != null && downloads.containsKey("client")) {
            Map<String, Object> client = (Map<String, Object>) downloads.get("client");
            String url = (String) client.get("url");

            File jarFile = new File(this.path + "\\versions\\" + version + "\\" + version + ".jar");
            jarFile.getParentFile().mkdirs();

            if (!jarFile.exists()) {
                downloadFile(url, jarFile);
            } else {
                MCLogger.info("Client jar already exists: " + jarFile.getPath());
            }
        }

        MCLogger.info("Download of version " + version + " completed!");
    }

    /**
     * Downloads a single file from a URL and saves it to the given destination.
     *
     * @param urlStr the file URL
     * @param destino the destination file
     */
    private void downloadFile(String urlStr, File destino) {
        try (BufferedInputStream in = new BufferedInputStream(new URL(urlStr).openStream());
             FileOutputStream fileOutputStream = new FileOutputStream(destino)) {

            byte[] dataBuffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(dataBuffer, 0, 1024)) != -1) {
                fileOutputStream.write(dataBuffer, 0, bytesRead);
            }

            MCLogger.info("Downloaded: " + destino.getPath());

        } catch (IOException e) {
            MCLogger.error("Failed to download: " + urlStr);
            e.printStackTrace();
        }
    }


    /**
     * Returns the absolute path of this instance.
     *
     * @return the instance path
     */
    public String getPath()
    {
        return this.path;
    }
    
    /**
     * Returns the version currently associated with this instance.
     *
     * @return the Minecraft version string, or {@code null} if not set
     */
    public String getVersion()
    {
    	return this.version;
    }
}
