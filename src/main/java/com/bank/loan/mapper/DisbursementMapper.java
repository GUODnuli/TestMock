package com.bank.loan.mapper;

import com.bank.loan.entity.DisbursementRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 放款记录Mapper（DAO层）
 */
@Mapper
public interface DisbursementMapper {

    @Select("SELECT * FROM DISBURSEMENT_RECORD WHERE RECORD_ID = #{recordId}")
    @Results({
        @Result(property = "recordId", column = "RECORD_ID"),
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "amount", column = "AMOUNT"),
        @Result(property = "fee", column = "FEE"),
        @Result(property = "targetAccount", column = "TARGET_ACCOUNT"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "transferRef", column = "TRANSFER_REF"),
        @Result(property = "failureReason", column = "FAILURE_REASON"),
        @Result(property = "createTime", column = "CREATE_TIME"),
        @Result(property = "updateTime", column = "UPDATE_TIME")
    })
    DisbursementRecord selectById(String recordId);

    @Select("SELECT * FROM DISBURSEMENT_RECORD WHERE LOAN_ID = #{loanId} ORDER BY CREATE_TIME DESC")
    @Results({
        @Result(property = "recordId", column = "RECORD_ID"),
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "amount", column = "AMOUNT"),
        @Result(property = "fee", column = "FEE"),
        @Result(property = "targetAccount", column = "TARGET_ACCOUNT"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "transferRef", column = "TRANSFER_REF"),
        @Result(property = "failureReason", column = "FAILURE_REASON"),
        @Result(property = "createTime", column = "CREATE_TIME"),
        @Result(property = "updateTime", column = "UPDATE_TIME")
    })
    List<DisbursementRecord> selectByLoanId(String loanId);

    @Select("SELECT COUNT(*) FROM DISBURSEMENT_RECORD WHERE LOAN_ID = #{loanId} AND STATUS = 'SUCCESS'")
    int countSuccessByLoanId(String loanId);

    @Insert("INSERT INTO DISBURSEMENT_RECORD (" +
            "RECORD_ID, LOAN_ID, AMOUNT, FEE, TARGET_ACCOUNT, STATUS, TRANSFER_REF, FAILURE_REASON, " +
            "CREATE_TIME, UPDATE_TIME" +
            ") VALUES (" +
            "#{recordId}, #{loanId}, #{amount}, #{fee}, #{targetAccount}, #{status}, #{transferRef}, #{failureReason}, " +
            "#{createTime}, #{updateTime}" +
            ")")
    int insert(DisbursementRecord record);
}
