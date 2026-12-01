package com.moewadeul.trust.identity.infrastructure;

import com.moewadeul.trust.identity.domain.IdentityVerification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IdentityVerificationInsertMapper {

    Integer lockCiBucket(@Param("bucket") int bucket);

    void insert(@Param("verification") IdentityVerification verification);
}
