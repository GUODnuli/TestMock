package com.bank.loan.external;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 外部征信服务
 * 模拟调用外部SOA服务获取客户信用评分
 * 
 * @author Bank System
 * @version 1.0
 */
@Slf4j
@Service
public class CreditService {

    /**
     * 查询客户信用评分
     * 模拟调用征信中心服务（CR_CREDIT_QUERY）
     * 
     * @param idNo 身份证号
     * @return 信用评分（350-950）
     */
    public Integer queryCreditScore(String idNo) {
        log.info("[External] 调用征信服务查询信用评分，idNo={}", maskIdNo(idNo));
        
        // 模拟外部服务调用延迟
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 根据身份证号生成模拟的信用评分（实际应调用外部SOA服务）
        int score = generateMockCreditScore(idNo);
        
        log.info("[External] 征信服务返回，idNo={}, creditScore={}", maskIdNo(idNo), score);
        return score;
    }

    /**
     * 查询客户征信报告
     * 模拟调用征信报告服务
     * 
     * @param idNo 身份证号
     * @param name 姓名
     * @return 征信报告
     */
    public CreditReport queryCreditReport(String idNo, String name) {
        log.info("[External] 调用征信报告服务，idNo={}, name={}", maskIdNo(idNo), name);
        
        // 模拟外部服务调用
        CreditReport report = new CreditReport();
        report.setIdNo(idNo);
        report.setName(name);
        report.setCreditScore(queryCreditScore(idNo));
        report.setCreditLevel(calculateCreditLevel(report.getCreditScore()));
        report.setOverdueCount(0); // 模拟无逾期
        report.setOverdueAmount(0L);
        report.setQueryCount(5); // 近三个月查询次数
        report.setRiskAlert(false);
        
        return report;
    }

    /**
     * 查询黑名单状态
     * 
     * @param idNo 身份证号
     * @return 是否在黑名单中
     */
    public Boolean isInBlacklist(String idNo) {
        log.info("[External] 调用黑名单查询服务，idNo={}", maskIdNo(idNo));
        
        // 模拟黑名单检查（实际应调用风控中心服务）
        return false; // 默认不在黑名单
    }

    // ========== 私有方法 ==========

    /**
     * 生成模拟信用评分
     * 使用身份证号的后几位生成可复现的模拟分数
     */
    private int generateMockCreditScore(String idNo) {
        if (idNo == null || idNo.length() < 6) {
            return 650; // 默认中等分数
        }
        
        // 使用身份证号后6位生成基础分数
        String last6 = idNo.substring(idNo.length() - 6);
        int baseScore = 350;
        int variable = 0;
        
        try {
            variable = Integer.parseInt(last6) % 500;
        } catch (NumberFormatException e) {
            variable = 300;
        }
        
        // 特殊测试账号处理（用于测试分支）
        if (idNo.contains("888888")) {
            return 800; // 高信用
        } else if (idNo.contains("666666")) {
            return 550; // 低信用
        } else if (idNo.contains("000000")) {
            return 400; // 极低信用（会被拒绝）
        }
        
        return baseScore + variable;
    }

    /**
     * 计算信用等级
     */
    private String calculateCreditLevel(int score) {
        if (score >= 750) {
            return "EXCELLENT"; // 优秀
        } else if (score >= 650) {
            return "GOOD"; // 良好
        } else if (score >= 600) {
            return "FAIR"; // 一般
        } else if (score >= 550) {
            return "POOR"; // 较差
        } else {
            return "BAD"; // 差
        }
    }

    /**
     * 脱敏身份证号
     */
    private String maskIdNo(String idNo) {
        if (idNo == null || idNo.length() < 10) {
            return idNo;
        }
        return idNo.substring(0, 6) + "****" + idNo.substring(idNo.length() - 4);
    }

    /**
     * 征信报告内部类
     */
    public static class CreditReport {
        private String idNo;
        private String name;
        private Integer creditScore;
        private String creditLevel;
        private Integer overdueCount;
        private Long overdueAmount;
        private Integer queryCount;
        private Boolean riskAlert;

        // Getters and Setters
        public String getIdNo() { return idNo; }
        public void setIdNo(String idNo) { this.idNo = idNo; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Integer getCreditScore() { return creditScore; }
        public void setCreditScore(Integer creditScore) { this.creditScore = creditScore; }

        public String getCreditLevel() { return creditLevel; }
        public void setCreditLevel(String creditLevel) { this.creditLevel = creditLevel; }

        public Integer getOverdueCount() { return overdueCount; }
        public void setOverdueCount(Integer overdueCount) { this.overdueCount = overdueCount; }

        public Long getOverdueAmount() { return overdueAmount; }
        public void setOverdueAmount(Long overdueAmount) { this.overdueAmount = overdueAmount; }

        public Integer getQueryCount() { return queryCount; }
        public void setQueryCount(Integer queryCount) { this.queryCount = queryCount; }

        public Boolean getRiskAlert() { return riskAlert; }
        public void setRiskAlert(Boolean riskAlert) { this.riskAlert = riskAlert; }
    }
}
