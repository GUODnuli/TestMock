package com.bank.loan.mapper;

import com.bank.loan.entity.RepaymentSchedule;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 还款计划Mapper（DAO层）
 */
@Mapper
public interface RepaymentMapper {

    @Select("SELECT * FROM REPAYMENT_SCHEDULE WHERE SCHEDULE_ID = #{scheduleId}")
    @Results({
        @Result(property = "scheduleId", column = "SCHEDULE_ID"),
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "period", column = "PERIOD"),
        @Result(property = "principal", column = "PRINCIPAL"),
        @Result(property = "interest", column = "INTEREST"),
        @Result(property = "totalAmount", column = "TOTAL_AMOUNT"),
        @Result(property = "penalty", column = "PENALTY"),
        @Result(property = "dueDate", column = "DUE_DATE"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "payTime", column = "PAY_TIME"),
        @Result(property = "createTime", column = "CREATE_TIME"),
        @Result(property = "updateTime", column = "UPDATE_TIME")
    })
    RepaymentSchedule selectById(String scheduleId);

    /**
     * 查询某贷款当前最早的PENDING期
     */
    @Select("SELECT * FROM REPAYMENT_SCHEDULE WHERE LOAN_ID = #{loanId} AND STATUS = 'PENDING' ORDER BY PERIOD ASC LIMIT 1")
    @Results({
        @Result(property = "scheduleId", column = "SCHEDULE_ID"),
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "period", column = "PERIOD"),
        @Result(property = "principal", column = "PRINCIPAL"),
        @Result(property = "interest", column = "INTEREST"),
        @Result(property = "totalAmount", column = "TOTAL_AMOUNT"),
        @Result(property = "penalty", column = "PENALTY"),
        @Result(property = "dueDate", column = "DUE_DATE"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "payTime", column = "PAY_TIME"),
        @Result(property = "createTime", column = "CREATE_TIME"),
        @Result(property = "updateTime", column = "UPDATE_TIME")
    })
    RepaymentSchedule selectCurrentPendingPeriod(String loanId);

    /**
     * 统计某贷款的PENDING期数
     */
    @Select("SELECT COUNT(*) FROM REPAYMENT_SCHEDULE WHERE LOAN_ID = #{loanId} AND STATUS = 'PENDING'")
    int countPendingByLoanId(String loanId);

    /**
     * 查询某贷款的全部还款计划
     */
    @Select("SELECT * FROM REPAYMENT_SCHEDULE WHERE LOAN_ID = #{loanId} ORDER BY PERIOD ASC")
    @Results({
        @Result(property = "scheduleId", column = "SCHEDULE_ID"),
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "period", column = "PERIOD"),
        @Result(property = "principal", column = "PRINCIPAL"),
        @Result(property = "interest", column = "INTEREST"),
        @Result(property = "totalAmount", column = "TOTAL_AMOUNT"),
        @Result(property = "penalty", column = "PENALTY"),
        @Result(property = "dueDate", column = "DUE_DATE"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "payTime", column = "PAY_TIME"),
        @Result(property = "createTime", column = "CREATE_TIME"),
        @Result(property = "updateTime", column = "UPDATE_TIME")
    })
    List<RepaymentSchedule> selectByLoanId(String loanId);

    @Update("UPDATE REPAYMENT_SCHEDULE SET " +
            "STATUS = #{status}, " +
            "PENALTY = #{penalty}, " +
            "PAY_TIME = #{payTime}, " +
            "UPDATE_TIME = #{updateTime} " +
            "WHERE SCHEDULE_ID = #{scheduleId}")
    int update(RepaymentSchedule schedule);

    @Insert("INSERT INTO REPAYMENT_SCHEDULE (" +
            "SCHEDULE_ID, LOAN_ID, PERIOD, PRINCIPAL, INTEREST, TOTAL_AMOUNT, PENALTY, " +
            "DUE_DATE, STATUS, PAY_TIME, CREATE_TIME, UPDATE_TIME" +
            ") VALUES (" +
            "#{scheduleId}, #{loanId}, #{period}, #{principal}, #{interest}, #{totalAmount}, #{penalty}, " +
            "#{dueDate}, #{status}, #{payTime}, #{createTime}, #{updateTime}" +
            ")")
    int insert(RepaymentSchedule schedule);

    /**
     * 将某贷款全部PENDING计划标记为PAID（提前还款时批量更新）
     */
    @Update("UPDATE REPAYMENT_SCHEDULE SET STATUS = 'PAID', PAY_TIME = NOW(), UPDATE_TIME = NOW() " +
            "WHERE LOAN_ID = #{loanId} AND STATUS = 'PENDING'")
    int markAllPendingAsPaid(String loanId);
}
