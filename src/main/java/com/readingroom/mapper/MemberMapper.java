package com.readingroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.Member;
import com.readingroom.dto.MemberResponse;

@Mapper
public interface MemberMapper {

    int countByLoginId(String loginId);

    void insert(Member member);

    Member findByLoginId(String loginId);

    Member findByIdForUpdate(Long id);

    List<MemberResponse> findAll();

    Member findById(Long id);

    void updateSuspendedUntil(Member member);
}
