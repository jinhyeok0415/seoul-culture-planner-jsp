package com.seoulgyeol.model;

import java.time.LocalDateTime;

/** 회원 (Model). 비밀번호 해시는 transient 라서 JSON 으로 직렬화되지 않는다. */
public class User {
    private long id;
    private String email;
    private transient String passwordHash;
    private String nickname;
    private LocalDateTime createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
