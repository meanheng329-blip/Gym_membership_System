package com.gms.session;

import com.gms.model.UserAccount;

public final class Session {
    private static Session instance;
    private UserAccount currentUser;

    private Session() {}

    public static synchronized Session getInstance() {
        if (instance == null) instance = new Session();
        return instance;
    }

    public UserAccount getCurrentUser() { return currentUser; }
    public void setCurrentUser(UserAccount user) { this.currentUser = user; }
    public void clear() { currentUser = null; }

    public boolean isLoggedIn() { return currentUser != null; }

    public boolean hasRole(UserAccount.Role... roles) {
        if (currentUser == null) return false;
        for (UserAccount.Role r : roles) if (currentUser.getRole() == r) return true;
        return false;
    }
}
