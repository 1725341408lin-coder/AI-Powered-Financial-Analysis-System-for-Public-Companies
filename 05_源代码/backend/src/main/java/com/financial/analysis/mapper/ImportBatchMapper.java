package com.financial.analysis.mapper;

import com.financial.analysis.domain.ImportBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ImportBatchMapper {

    int insert(ImportBatch record);

    int updateById(ImportBatch record);

    int deleteById(@Param("id") Long batchId);

    ImportBatch selectById(@Param("id") Long batchId);

    List<ImportBatch> selectList(ImportBatch record);

    long count(ImportBatch record);

}
