package org.nerdola.mcmanager.util;

/**
 * Handles user authentication and account data management.
 * <p>
 * Supports online authentication (via Microsoft/Ely.by) and 
 * offline mode fallback. Stores and exposes the current 
 * username, UUID, and access token.
 */
public class Login {

    private String username = "Steve";
    private String uuid = "";
    private String token = "0";

    /**
     * Performs an online login using Microsoft/Ely.by authentication.
     * <p>
     * After a successful login, updates the internal username, UUID, 
     * and access token fields.
     *
     * @throws Exception if authentication fails or the login process 
     *                   encounters an error
     */
    public void login(boolean InWindow) throws Exception {
        String[] dataAccount = MicrosoftGetting.getAccount(InWindow);

        this.username = dataAccount[0];
        this.uuid = dataAccount[1];
        this.token = dataAccount[2];
    }

    /**
     * Returns the current account information.
     *
     * @return an array containing:
     *         <ul>
     *           <li>index 0 - username</li>
     *           <li>index 1 - UUID</li>
     *           <li>index 2 - access token</li>
     *         </ul>
     */
    public String[] getAccount() {
        return new String[] { this.username, this.uuid, this.token };
    }

    /**
     * Switches to offline mode with the provided username.
     * <p>
     * Resets UUID and token to empty/default values.
     *
     * @param username the username to use in offline mode
     */
    public void setOfflineMode(String username) {
        this.username = username;
        this.uuid = "";
        this.token = "0";

        MCLogger.info("Offline mode enabled.");
    }

    /**
     * Prints the current account information (username, UUID, token)
     * to the logger in a human-readable format.
     */
    public void printAccount() {
        MCLogger.info("---- Account Info ----");
        MCLogger.info("Username: " + this.username);
        MCLogger.info("UUID:     " + (this.uuid.isEmpty() ? "(null)" : this.uuid));
        MCLogger.info("Token:    " + (this.token == null ? "(null)" : this.token));
        MCLogger.info("-----------------------");
    }
}
