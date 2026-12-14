package com.gms.model;

public class UserAccount {
    private int id;
    private String username;
    private String passwordHash;
    private Role role;
    private Integer memberId;   // null for ADMIN/STAFF/TRAINER
    private String displayName; // joined from member when available

    public enum Role { ADMIN, STAFF, TRAINER, MEMBER }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Integer getMemberId() { return memberId; }
    public void setMemberId(Integer memberId) { this.memberId = memberId; }

    public String getDisplayName() { return displayName == null ? username : displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public boolean isAdmin()  { return role == Role.ADMIN; }
    public boolean isStaff()  { return role == Role.STAFF; }
    public boolean isMember() { return role == Role.MEMBER; }
}
