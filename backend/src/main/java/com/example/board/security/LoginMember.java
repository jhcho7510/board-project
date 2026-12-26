package com.example.board.security;

import com.example.board.entity.Member;
import com.example.board.entity.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * 로그인한 사용자 정보 (Spring Security 의 UserDetails 구현체)
 *
 * 로그인에 성공하면 이 객체가 세션(SecurityContext)에 저장되고,
 * 컨트롤러에서는 @AuthenticationPrincipal LoginMember 로 꺼내 씁니다.
 * 엔티티(Member)를 세션에 직접 넣지 않고 필요한 값만 복사해 둡니다.
 */
public class LoginMember implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final String nickname;
    private final Role role;

    /** JPA: 엔티티에서 복사 */
    public LoginMember(Member member) {
        this(member.getId(), member.getUsername(), member.getPassword(), member.getNickname(), member.getRole());
    }

    /** MyBatis 등: 값을 직접 받아서 생성 */
    public LoginMember(Long id, String username, String password, String nickname, Role role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getNickname() { return nickname; }
    public Role getRole() { return role; }
    public boolean isAdmin() { return role == Role.ADMIN; }

    @Override public String getUsername() { return username; }
    @Override public String getPassword() { return password; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // ROLE_USER 또는 ROLE_ADMIN → SecurityConfig 의 hasRole("ADMIN") 검사에 사용
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
