package com.financial.analysis.mapper;

import com.financial.analysis.domain.ImportError;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ImportErrorMapper {

    int insert(ImportError record);

    int updateById(ImportError record);

    int deleteById(@Param("id") Long errorId);

    ImportError selectById(@Param("id") Long errorId);

    List<ImportError> selectList(ImportError record);

    long count(ImportError record);

}
