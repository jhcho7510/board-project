package com.example.board.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 회원 엔티티 = DB의 member 테이블
 * 비밀번호는 절대 평문으로 저장하지 않고 BCrypt 해시값을 저장합니다.
 */
@Entity
@Table(name = "member")
@EntityListeners(AuditingEntityListener.class)
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 로그인 아이디 (중복 불가) */
    @Column(nullable = false, unique = true, length = 20)
    private String username;

    /** BCrypt 해시 (항상 60자) */
    @Column(nullable = false, length = 100)
    private String password;

    /** 화면에 표시되는 이름 = 게시글 작성자 (중복 불가) */
    @Column(nullable = false, unique = true, length = 20)
    private String nickname;

    /**
     * 권한 (USER / ADMIN) — 문자열로 저장 (@Enumerated(STRING): 순서가 바뀌어도 안전)
     * @ColumnDefault: 기존 DB(ddl-auto: update)에 칸이 추가될 때 기존 회원은 USER 로 채워짐
     * @JdbcTypeCode(VARCHAR): H2 전용 enum 타입 대신 어느 DB 에서나 쓰는 varchar 칸으로 만듦
     *   (Hibernate 가 check (role in ('USER','ADMIN')) 제약을 함께 만들어 잘못된 값 저장을 막음.
     *    나중에 권한을 추가하면 이 check 제약도 수정해야 합니다)
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @ColumnDefault("'USER'")
    @Column(nullable = false, length = 10)
    private Role role = Role.USER;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    protected Member() {
    }

    /** 일반 회원 (회원가입) */
    public Member(String username, String encodedPassword, String nickname) {
        this(username, encodedPassword, nickname, Role.USER);
    }

    public Member(String username, String encodedPassword, String nickname, Role role) {
        this.username = username;
        this.password = encodedPassword;
        this.nickname = nickname;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getNickname() { return nickname; }
    public Role getRole() { return role; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
