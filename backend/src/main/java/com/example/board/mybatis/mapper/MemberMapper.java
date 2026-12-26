package com.example.board.mybatis.mapper;

import com.example.board.mybatis.domain.MemberVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;

/**
 * 회원 SQL — XML 대신 어노테이션(@Select, @Insert)에 SQL 을 쓰는 방식의 예
 *
 * 짧고 고정된 SQL 은 어노테이션이 간단하고,
 * 조건에 따라 바뀌는 SQL(동적 SQL)이나 긴 SQL 은 XML(PostMapper.xml)이 읽기 쉽습니다.
 */
@Mapper
public interface MemberMapper {

    String COLUMNS = "id, username, password, nickname, role, created_at";

    @Select("SELECT " + COLUMNS + " FROM member WHERE username = #{username}")
    Optional<MemberVO> findByUsername(String username);

    @Select("SELECT " + COLUMNS + " FROM member WHERE id = #{id}")
    Optional<MemberVO> findById(Long id);

    @Select("SELECT COUNT(*) > 0 FROM member WHERE username = #{username}")
    boolean existsByUsername(String username);

    @Select("SELECT COUNT(*) > 0 FROM member WHERE nickname = #{nickname}")
    boolean existsByNickname(String nickname);

    /** 실행 후 DB 가 만든 id 가 member.id 에 채워짐 */
    @Insert("""
            INSERT INTO member (username, password, nickname, role, created_at)
            VALUES (#{username}, #{password}, #{nickname}, #{role}, #{createdAt})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(MemberVO member);
}
