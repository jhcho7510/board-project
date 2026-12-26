package com.example.board.mybatis.domain;

import com.example.board.dto.PlaceResponse;

/**
 * post_place 테이블 한 행 (여행 글의 장소, MyBatis 용 VO)
 */
public class PlaceVO {

    private Long id;
    private Long postId;
    private int seq;           // 방문 순서 (1부터)
    private String name;
    private String address;
    private double latitude;
    private double longitude;

    public PlaceVO() {
    }

    public PlaceVO(int seq, String name, String address, double latitude, double longitude) {
        this.seq = seq;
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public PlaceResponse toResponse() {
        return new PlaceResponse(seq, name, address, latitude, longitude);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
}
