package com.github.sbonjour.my_cloud.filter;

import java.util.UUID;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.entity.User;

public record MediaAssetFilter(
    User owner,
    FileType fileType,
    UUID albumId,
    boolean deleted
){}
