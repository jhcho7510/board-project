package com.example.board.mybatis.domain;

import com.example.board.dto.MemberResponse;
import com.example.board.entity.Role;
import com.example.board.security.LoginMember;

import java.time.LocalDateTime;

/**
 * member 테이블 한 행 (MyBatis 용 VO)
 * role 은 문자열('USER'/'ADMIN') 칸 ↔ Role enum 으로 MyBatis 가 이름 그대로 변환합니다.
 */
public class MemberVO {

    private Long id;
    private String username;
    private String password;   // BCrypt 해시
    private String nickname;
    private Role role;
    private LocalDateTime createdAt;

    public MemberVO() {
    }

    public MemberVO(String username, String encodedPassword, String nickname, Role role) {
        this.username = username;
        this.password = encodedPassword;
        this.nickname = nickname;
        this.role = role;
    }

    public MemberResponse toResponse() {
        return new MemberResponse(id, username, nickname, role.name());
    }

    public LoginMember toLoginMember() {
        return new LoginMember(id, username, password, nickname, role);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
