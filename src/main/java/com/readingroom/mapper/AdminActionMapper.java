package com.readingroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.AdminAction;
import com.readingroom.dto.AdminActionResponse;

@Mapper
public interface AdminActionMapper {

    void insert(AdminAction action);

    List<AdminActionResponse> findRecent();
}
