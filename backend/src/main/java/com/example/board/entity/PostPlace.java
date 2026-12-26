package com.example.board.entity;

import jakarta.persistence.*;

/**
 * 여행 글의 장소 = DB의 post_place 테이블 (글 1 : 장소 N)
 *
 * 지도 연동 카테고리(예: 여행)의 글에서만 사용합니다.
 * seq 순서대로 지도에 번호 마커와 이동 경로(선)를 그립니다.
 */
@Entity
@Table(name = "post_place")
public class PostPlace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    /** 방문 순서 (1부터) */
    @Column(nullable = false)
    private int seq;

    /** 장소 이름 (예: 경복궁) */
    @Column(nullable = false, length = 100)
    private String name;

    /** 주소 (검색·지도 클릭 시 자동으로 채워짐, 없을 수 있음) */
    @Column(length = 255)
    private String address;

    @Column(nullable = false)
    private double latitude;   // 위도  -90 ~ 90

    @Column(nullable = false)
    private double longitude;  // 경도 -180 ~ 180

    protected PostPlace() {
    }

    PostPlace(Post post, int seq, String name, String address, double latitude, double longitude) {
        this.post = post;
        this.seq = seq;
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public Long getId() { return id; }
    public int getSeq() { return seq; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
}
