package org.nerdola.mcmanager.minecraft;

import java.util.List;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Map;

import org.nerdola.mcmanager.util.Login;

import com.google.gson.Gson;

/**
 * Utility class for managing Minecraft instances, version data, libraries, and launch options.
 * <p>
 * Provides methods to read version JSON files, retrieve library paths, access asset indexes,
 * build launch options, and execute the Minecraft client.
 */
public class MCManager {
	
    /**
     * Reads the version JSON data from disk for a specific Minecraft version.
     *
     * @param version the Minecraft version ID (e.g., "1.20.1")
     * @param minecraft_path the base path to the Minecraft installation
     * @return a map representing the version JSON, or {@code null} if not found
     */
	public static Map<String, Object> get_version_data(String version, String minecraft_path)
	{
		Path version_path = Paths.get(minecraft_path, "versions", version);
		Path json_path = Paths.get(version_path.toString(), version + ".json");
		
		try {
			FileReader file = new FileReader(json_path.toString());
			Gson gson = new Gson();
			
			Map<String, Object> data = gson.fromJson(file, Map.class);
			
			return data;
				
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}
		return null;
	}
	
    /**
     * Retrieves the full paths of all libraries required by a specific version.
     *
     * @param data the version JSON data
     * @param minecraft_path the base path to the Minecraft installation
     * @return a list of absolute paths to library files
     */
	public static List<String> get_libraries(Map<String, Object> data, String miencraft_path)
	{
		List<String> libraries = new ArrayList<>();
		
		List<Map<String, Object>> libs = (List<Map<String, Object>>) data.get("libraries");
		
		if(libs != null)
		{
			for (Map<String, Object> lib : libs)
			{
				Map<String, Object> downloads = (Map<String, Object>) lib.get("downloads");
				Map<String, Object> artifact  = (Map<String, Object>) downloads.get("artifact");
				String path = (String) artifact.get("path");
				
				String fullpath = Paths.get(miencraft_path, "libraries", path).toString();
				libraries.add(fullpath);
			}
		}
		return libraries;
	}
	
	/**
     * Reads the asset index JSON from disk.
     *
     * @param assetIndex the asset index ID (e.g., "1.20")
     * @param minecraft_path the base path to the Minecraft installation
     * @return a map representing the asset index JSON, or {@code null} if not found
     */
	public static Map<String, Object> get_asset_index(String assetIndex, String minecraft_path) {
	    Path indexPath = Paths.get(minecraft_path, "assets", "indexes", assetIndex + ".json");

	    try (FileReader file = new FileReader(indexPath.toString())) {
	        Gson gson = new Gson();
	        Map<String, Object> data = gson.fromJson(file, Map.class);
	        return data;
	    } catch (FileNotFoundException e) {
	        System.err.println("Asset index não encontrado: " + indexPath);
	    } catch (IOException e) {
	        e.printStackTrace();
	    }

	    return null;
	}
	
	/**
	 * Builds a list of command-line options to launch Minecraft with the specified parameters.
	 *
	 * @param user the logged-in {@link Login} user
	 * @param memory the JVM memory argument (e.g., "-Xmx2G")
	 * @param version the Minecraft version to launch
	 * @param path the Minecraft installation path
	 * @param java_path the path to the Java executable
	 * @return a list of command-line arguments for launching Minecraft
	 */
	public static List<String> get_options(Login user, String memory, String version, String path, String java_path) {
	    String username = user.getAccount()[0];
	    String UUID = user.getAccount()[1];
	    String token = user.getAccount()[2];

	    Path version_path = Paths.get(path, "versions", version);
	    Path jar_path = Paths.get(version_path.toString(), version + ".jar");

	    Map<String, Object> data = get_version_data(version, path);

	    List<String> libraries = get_libraries(data, path);
	    libraries.add(jar_path.toString());
	    String classpath = String.join(File.pathSeparator, libraries);

	    String mainClass = (String) data.get("mainClass");

	    List<String> gameArgs = new ArrayList<>();
	    gameArgs.add("--username"); gameArgs.add(username);
	    gameArgs.add("--version"); gameArgs.add(version);
	    gameArgs.add("--gameDir"); gameArgs.add(path);
	    gameArgs.add("--assetsDir"); gameArgs.add(Paths.get(path, "assets").toString());
	    gameArgs.add("--assetIndex"); gameArgs.add((String) data.get("assets"));
	    gameArgs.add("--versionType"); gameArgs.add((String) data.get("type"));

	    // Only add online arguments if they exist
	    if (token != null && !token.isEmpty() && UUID != null && !UUID.isEmpty()) {
	        gameArgs.add("--accessToken"); gameArgs.add(token);
	        gameArgs.add("--uuid"); gameArgs.add(UUID);   // <-- agora com a flag correta
	        gameArgs.add("--userType"); gameArgs.add("msa");
	        gameArgs.add("--userProperties"); gameArgs.add("{}"); // quase sempre vazio
	    } else {
	        // Offline mode
	        gameArgs.add("--userType"); gameArgs.add("legacy"); // legacy = offline
	        gameArgs.add("--uuid"); gameArgs.add("0");          // uuid dummy no offline
	        gameArgs.add("--accessToken"); gameArgs.add("0");   // token dummy no offline
	        gameArgs.add("--userProperties"); gameArgs.add("{}");
	    }


	    List<String> javaCommand = new ArrayList<>();
	    javaCommand.add(java_path);
	    javaCommand.add(memory);
	    javaCommand.add("-cp");
	    javaCommand.add(classpath);
	    javaCommand.add(mainClass);
	    javaCommand.addAll(gameArgs);

	    return javaCommand;
	}

    /**
     * Converts a list of command-line options into a single string command.
     *
     * @param options the list of arguments
     * @return a single string representing the full command
     */
	public static String get_command(List<String> options)
	{
		return String.join(" ", options);
	}
	
    /**
     * Initializes and runs Minecraft using the provided command-line options.
     * <p>
     * Outputs the username and standard logs to the console.
     *
     * @param options the list of command-line arguments to execute
     */
	public static void initialization(List<String> options) {
        if (options.size() > 6) {
            System.out.println("MCManager User: " + options.get(6));
        }

        System.out.println("__________________________________________");

        // Executa o comando
        ProcessBuilder pb = new ProcessBuilder(options);
        pb.inheritIO();

        try {
            Process process = pb.start();
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
	
}
