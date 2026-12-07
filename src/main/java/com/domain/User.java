package com.domain;

public class User {
    private Integer id;
    private String username;
    private String password;
    private String created_at;
    public Integer getId() { return id; }
    public void setId(Integer N) { this.id = N; }
    public String getUsername() { return username; }
    public void setUsername(String N) { this.username = N; }
    public String getPassword() { return password; }
    public void setPassword(String N) { this.password = N; }
    public String getCreated_at() { return created_at; }
    public void setCreated_at(String N) { this.created_at = N; }
    public User(Integer id, String username, String password, String created_at) {
        setId(id);
        setUsername(username);
        setPassword(password);
        setCreated_at(created_at);
    }
}
