package com.dormpocket.modules.auth.entity;

public final class NewAccount {
    private Long id;
    private final String username;
    private final String nickname;
    private final String passwordHash;

    public NewAccount(String username, String nickname, String passwordHash) {
        this.username = username;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public String getNickname() { return nickname; }
    public String getPasswordHash() { return passwordHash; }
}
