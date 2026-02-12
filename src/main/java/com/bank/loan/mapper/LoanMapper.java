package com.bank.loan.mapper;

import com.bank.loan.entity.LoanApplication;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 贷款申请Mapper（DAO层）
 * MyBatis数据访问接口
 * 
 * @author Bank System
 * @version 1.0
 */
@Mapper
public interface LoanMapper {

    /**
     * 根据ID查询贷款申请
     * 
     * @param loanId 贷款编号
     * @return 贷款申请实体
     */
    @Select("SELECT * FROM LOAN_APPLICATION WHERE LOAN_ID = #{loanId} AND DELETED = 0")
    @Results({
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "customerId", column = "CUSTOMER_ID"),
        @Result(property = "amount", column = "AMOUNT"),
        @Result(property = "loanType", column = "LOAN_TYPE"),
        @Result(property = "term", column = "TERM"),
        @Result(property = "repaymentMethod", column = "REPAYMENT_METHOD"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "applicantName", column = "APPLICANT_NAME"),
        @Result(property = "idNo", column = "ID_NO"),
        @Result(property = "mobile", column = "MOBILE"),
        @Result(property = "purpose", column = "PURPOSE"),
        @Result(property = "interestRate", column = "INTEREST_RATE"),
        @Result(property = "totalInterest", column = "TOTAL_INTEREST"),
        @Result(property = "monthlyPayment", column = "MONTHLY_PAYMENT"),
        @Result(property = "useCoupon", column = "USE_COUPON"),
        @Result(property = "couponId", column = "COUPON_ID"),
        @Result(property = "riskLevel", column = "RISK_LEVEL"),
        @Result(property = "riskScore", column = "RISK_SCORE"),
        @Result(property = "reviewerId", column = "REVIEWER_ID"),
        @Result(property = "reviewComment", column = "REVIEW_COMMENT"),
        @Result(property = "reviewTime", column = "REVIEW_TIME"),
        @Result(property = "createTime", column = "CREATE_TIME"),
        @Result(property = "updateTime", column = "UPDATE_TIME"),
        @Result(property = "version", column = "VERSION"),
        @Result(property = "deleted", column = "DELETED")
    })
    LoanApplication selectById(String loanId);

    /**
     * 插入贷款申请
     * 
     * @param application 贷款申请实体
     * @return 影响行数
     */
    @Insert("INSERT INTO LOAN_APPLICATION (" +
            "LOAN_ID, CUSTOMER_ID, AMOUNT, LOAN_TYPE, TERM, REPAYMENT_METHOD, " +
            "STATUS, APPLICANT_NAME, ID_NO, MOBILE, PURPOSE, " +
            "INTEREST_RATE, TOTAL_INTEREST, MONTHLY_PAYMENT, " +
            "USE_COUPON, COUPON_ID, RISK_LEVEL, RISK_SCORE, " +
            "CREATE_TIME, UPDATE_TIME, VERSION, DELETED" +
            ") VALUES (" +
            "#{loanId}, #{customerId}, #{amount}, #{loanType}, #{term}, #{repaymentMethod}, " +
            "#{status}, #{applicantName}, #{idNo}, #{mobile}, #{purpose}, " +
            "#{interestRate}, #{totalInterest}, #{monthlyPayment}, " +
            "#{useCoupon}, #{couponId}, #{riskLevel}, #{riskScore}, " +
            "#{createTime}, #{updateTime}, #{version}, #{deleted}" +
            ")")
    int insert(LoanApplication application);

    /**
     * 更新贷款申请
     * 
     * @param application 贷款申请实体
     * @return 影响行数
     */
    @Update("UPDATE LOAN_APPLICATION SET " +
            "STATUS = #{status}, " +
            "REVIEWER_ID = #{reviewerId}, " +
            "REVIEW_COMMENT = #{reviewComment}, " +
            "REVIEW_TIME = #{reviewTime}, " +
            "UPDATE_TIME = #{updateTime}, " +
            "UPDATE_BY = #{updateBy}, " +
            "VERSION = VERSION + 1 " +
            "WHERE LOAN_ID = #{loanId} AND VERSION = #{version}")
    int update(LoanApplication application);

    /**
     * 根据客户ID查询贷款列表
     * 
     * @param customerId 客户编号
     * @return 贷款申请列表
     */
    @Select("SELECT * FROM LOAN_APPLICATION WHERE CUSTOMER_ID = #{customerId} AND DELETED = 0 ORDER BY CREATE_TIME DESC")
    @Results({
        @Result(property = "loanId", column = "LOAN_ID"),
        @Result(property = "customerId", column = "CUSTOMER_ID"),
        @Result(property = "amount", column = "AMOUNT"),
        @Result(property = "loanType", column = "LOAN_TYPE"),
        @Result(property = "term", column = "TERM"),
        @Result(property = "status", column = "STATUS"),
        @Result(property = "interestRate", column = "INTEREST_RATE"),
        @Result(property = "createTime", column = "CREATE_TIME")
    })
    List<LoanApplication> selectByCustomerId(String customerId);

    /**
     * 根据状态查询贷款列表
     * 
     * @param status 状态
     * @return 贷款申请列表
     */
    @Select("SELECT * FROM LOAN_APPLICATION WHERE STATUS = #{status} AND DELETED = 0")
    List<LoanApplication> selectByStatus(String status);

    /**
     * 逻辑删除贷款申请
     * 
     * @param loanId 贷款编号
     * @return 影响行数
     */
    @Update("UPDATE LOAN_APPLICATION SET DELETED = 1, UPDATE_TIME = NOW() WHERE LOAN_ID = #{loanId}")
    int deleteById(String loanId);

    /**
     * 统计某状态的贷款数量
     * 
     * @param status 状态
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM LOAN_APPLICATION WHERE STATUS = #{status} AND DELETED = 0")
    int countByStatus(String status);
}
