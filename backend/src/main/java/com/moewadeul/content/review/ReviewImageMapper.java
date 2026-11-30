package com.moewadeul.content.review;

import com.moewadeul.content.image.AttachableImageMapper;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface ReviewImageMapper extends AttachableImageMapper {

    List<ReviewImageRow> selectByReviewIds(@Param("reviewIds") Collection<Long> reviewIds);
}
