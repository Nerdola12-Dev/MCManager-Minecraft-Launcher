package org.nerdola.mcmanager.util;

import java.awt.Desktop;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import javax.swing.JOptionPane;
import javax.swing.JTextField;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
/**
 * Provides utilities for authenticating a Microsoft account and retrieving
 * Minecraft credentials (username, UUID, and access token).
 * This class implements the full OAuth2 login flow for Microsoft accounts,
 * including Xbox Live and XSTS authentication, in order to obtain a valid
 * Minecraft access token. It supports both console-based input and a Swing-based
 * input dialog for the redirect URL.
 */
public class MicrosoftGetting {

	/** Microsoft OAuth client ID for Minecraft login. */
    public static final String CLIENT_ID = "00000000402b5328";

    /** Redirect URI for desktop login flow. */
    private static final String REDIRECT_URI = "https://login.live.com/oauth20_desktop.srf";

    /** Required authentication scopes. */
    private static final String SCOPES = "XboxLive.signin offline_access";

    /** Gson instance for JSON serialization/deserialization. */
    private static final Gson gson = new Gson();
    
    /**
     * Private constructor to prevent instantiation.
     * <p> * This is a utility class with only static methods.
     * </p>
     */
    private MicrosoftGetting() {
		// TODO Auto-generated constructor stub
	}
    
    /**
     * Executes the full authentication flow.
     *
     * @param inwindow {@code true} to use a Swing input dialog for the redirect URL,
     * 				   {@code false} to use console input.
     *
     * @return a string array containing:
     *         <ul>
     *           <li>index 0 - username</li>
     *           <li>index 1 - UUID</li>
     *           <li>index 2 - Minecraft access token</li>
     *         </ul>
     * @throws Exception if the authentication fails at any stage
     */
    public static String[] getAccount(boolean inwindow) throws Exception {
        String authCode;
        
        if(inwindow) authCode = requestAuthCode(); else authCode = getAuthCode();
        
        JsonObject tokens = getAccessToken(authCode);
        JsonObject xbox = xboxAuth(tokens.get("access_token").getAsString());
        JsonObject xsts = xstsAuth(xbox.get("Token").getAsString());
        JsonObject mc = minecraftAuth(xsts.get("Token").getAsString(), 
                        xbox.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString());
        JsonObject profile = getProfile(mc.get("access_token").getAsString());
        
        return new String[] {
                profile.get("name").getAsString(),
                profile.get("id").getAsString(),
                mc.get("access_token").getAsString()
        };
    }

    /**
     * Opens a browser window for Microsoft login and prompts the user 
     * to paste back the redirect URL.
     *
     * @return the extracted authorization code
     * @throws IOException if the browser cannot be opened or input fails
     */
    private static String getAuthCode() throws IOException {
        String authUrl = String.format(
            "https://login.live.com/oauth20_authorize.srf?client_id=%s&response_type=code&redirect_uri=%s&scope=%s",
            CLIENT_ID,
            URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8),
            URLEncoder.encode(SCOPES, StandardCharsets.UTF_8)
        );

        MCLogger.info("Opening the Browser for Login...");
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI.create(authUrl));
        } else {
            MCLogger.info("Open this tab manually: " + authUrl);
        }

        Scanner scanner = new Scanner(System.in);
        String code = null;
        while (code == null || code.isEmpty()) {
        	MCLogger.input("After login, Enter the URL:");
            String input = scanner.nextLine().trim();
            code = extractCodeFromUrl(input);
            if (code == null || code.isEmpty()) {
            	MCLogger.warn("I couldn't find the 'code' parameter in that URL. Try pasting the full URL again.");
            }
        }
        return code;
    }
    
    /**
     * Opens the browser for Microsoft login and shows a Swing dialog
     * asking the user to paste the redirect URL.
     *
     * @return the authorization code extracted from the URL
     */
    private static String requestAuthCode() {
        String authUrl = String.format(
            "https://login.live.com/oauth20_authorize.srf?client_id=%s&response_type=code&redirect_uri=%s&scope=%s",
            CLIENT_ID,
            URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8),
            URLEncoder.encode(SCOPES, StandardCharsets.UTF_8)
        );

        MCLogger.info("Opening the Browser for Login...");
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(authUrl));
            } else {
                MCLogger.info("Open this tab manually: " + authUrl);
            }
        } catch (IOException ex) {
            MCLogger.error("Failed to open browser.");
        }

        final JTextField inputField = new JTextField(40);
        Object[] message = {
            "After login, paste the full redirect URL here:",
            inputField
        };

        String code = null;
        while (code == null || code.isEmpty()) {
            int option = JOptionPane.showConfirmDialog(
                null, 
                message, 
                "Microsoft Login", 
                JOptionPane.OK_CANCEL_OPTION, 
                JOptionPane.PLAIN_MESSAGE
            );

            if (option == JOptionPane.OK_OPTION) {
                String input = inputField.getText().trim();
                code = extractCodeFromUrl(input);
                if (code == null || code.isEmpty()) {
                    JOptionPane.showMessageDialog(
                        null,
                        "Could not find the 'code' parameter in the URL. Please try again.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );
                }
            } else {
                MCLogger.warn("Login cancelled by user.");
                break;
            }
        }
        return code;
    }

    
    /**
     * Extracts the {@code code} query parameter from a redirect URL.
     *
     * @param url the redirect URL provided by Microsoft after login
     * @return the authorization code, or {@code null} if not found
     */
    private static String extractCodeFromUrl(String url) {
        if (url == null) return null;
        // procura "code=" em qualquer parte da string
        int idx = url.indexOf("code=");
        if (idx == -1) {
            // às vezes a URL pode vir percent-encoded ou como fragment; vamos tentar encontrar "?" e parsear query
            try {
                URI uri = new URI(url);
                String query = uri.getRawQuery();
                if (query != null) {
                    String found = getQueryParamValue(query, "code");
                    if (found != null) return urlDecode(found);
                }
                // se não houver query, também pode ter fragment com parâmetros
                String frag = uri.getRawFragment();
                if (frag != null) {
                    String found = getQueryParamValue(frag, "code");
                    if (found != null) return urlDecode(found);
                }
            } catch (URISyntaxException e) {
                // ignora e tenta fallback abaixo
            }
            return null;
        }
        int start = idx + 5; // comprimento de "code=" == 5
        int end = url.indexOf('&', start);
        String raw = (end == -1) ? url.substring(start) : url.substring(start, end);
        return urlDecode(raw);
    }

    /**
     * Extracts a specific parameter value from a query string.
     *
     * @param query the query string (e.g., {@code key=value&foo=bar})
     * @param name the parameter name to look for
     * @return the parameter value, or {@code null} if not found
     */
    private static String getQueryParamValue(String query, String name) {
        String[] pairs = query.split("&");
        for (String p : pairs) {
            int eq = p.indexOf('=');
            if (eq != -1) {
                String key = p.substring(0, eq);
                String val = p.substring(eq + 1);
                if (key.equals(name)) return val;
            }
        }
        return null;
    }
    
    /**
     * Decodes a URL-encoded string using UTF-8.
     *
     * @param s the encoded string
     * @return the decoded string
     */
    private static String urlDecode(String s) {
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return s;
        }
    }

    /**
     * Exchanges the authorization code for access/refresh tokens.
     *
     * @param authCode the authorization code
     * @return a JSON object containing access/refresh tokens
     * @throws IOException if the request fails
     */
    private static JsonObject getAccessToken(String authCode) throws IOException {
        String urlParameters = String.format(
            "client_id=%s&code=%s&grant_type=authorization_code&redirect_uri=%s&scope=%s",
            CLIENT_ID,
            URLEncoder.encode(authCode, StandardCharsets.UTF_8),
            URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8),
            URLEncoder.encode(SCOPES, StandardCharsets.UTF_8)
        );

        return postForm("https://login.live.com/oauth20_token.srf", urlParameters);
    }

    /**
     * Authenticates with Xbox Live using the Microsoft access token.
     *
     * @param accessToken the Microsoft access token
     * @return a JSON object containing the Xbox Live token
     * @throws IOException if the request fails
     */
    private static JsonObject xboxAuth(String accessToken) throws IOException {
        JsonObject payload = new JsonObject();
        JsonObject properties = new JsonObject();
        properties.addProperty("AuthMethod", "RPS");
        properties.addProperty("SiteName", "user.auth.xboxlive.com");
        properties.addProperty("RpsTicket", "d=" + accessToken);

        payload.add("Properties", properties);
        payload.addProperty("RelyingParty", "http://auth.xboxlive.com");
        payload.addProperty("TokenType", "JWT");

        return postJson("https://user.auth.xboxlive.com/user/authenticate", payload);
    }

    /**
     * Authenticates with XSTS using the Xbox Live token.
     *
     * @param xboxToken the Xbox Live token
     * @return a JSON object containing the XSTS token
     * @throws IOException if the request fails
     */
    private static JsonObject xstsAuth(String xboxToken) throws IOException {
        JsonObject payload = new JsonObject();
        JsonObject properties = new JsonObject();
        properties.addProperty("SandboxId", "RETAIL");
        properties.add("UserTokens", gson.toJsonTree(new String[]{xboxToken}));

        payload.add("Properties", properties);
        payload.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        payload.addProperty("TokenType", "JWT");

        return postJson("https://xsts.auth.xboxlive.com/xsts/authorize", payload);
    }

    /**
     * Authenticates with Minecraft services using the XSTS token.
     *
     * @param xstsToken the XSTS token
     * @param uhs the Xbox user hash
     * @return a JSON object containing the Minecraft access token
     * @throws IOException if the request fails
     */
    private static JsonObject minecraftAuth(String xstsToken, String uhs) throws IOException {
        JsonObject payload = new JsonObject();
        payload.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xstsToken);

        return postJson("https://api.minecraftservices.com/authentication/login_with_xbox", payload);
    }

    /**
     * Retrieves the player's Minecraft profile.
     *
     * @param minecraftToken the Minecraft access token
     * @return a JSON object containing profile details (username, UUID)
     * @throws IOException if the request fails
     */
    private static JsonObject getProfile(String minecraftToken) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL("https://api.minecraftservices.com/minecraft/profile").openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Authorization", "Bearer " + minecraftToken);

        try (InputStream is = conn.getInputStream()) {
            return gson.fromJson(new InputStreamReader(is), JsonObject.class);
        }
    }

    /**
     * Sends a POST request with form-encoded parameters.
     *
     * @param urlStr the request URL
     * @param urlParameters the encoded form data
     * @return the JSON response as a {@link JsonObject}
     * @throws IOException if the request fails
     */
    private static JsonObject postForm(String urlStr, String urlParameters) throws IOException {
        byte[] postData = urlParameters.getBytes(StandardCharsets.UTF_8);
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(postData);
        }

        try (InputStream is = conn.getInputStream()) {
            return gson.fromJson(new InputStreamReader(is), JsonObject.class);
        }
    }
    
    /**
     * Sends a POST request with a JSON body.
     *
     * @param urlStr the request URL
     * @param json the JSON payload
     * @return the JSON response as a {@link JsonObject}
     * @throws IOException if the request fails
     */
    private static JsonObject postJson(String urlStr, JsonObject json) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(json.toString().getBytes(StandardCharsets.UTF_8));
        }

        try (InputStream is = conn.getInputStream()) {
            return gson.fromJson(new InputStreamReader(is), JsonObject.class);
        }
    }
}