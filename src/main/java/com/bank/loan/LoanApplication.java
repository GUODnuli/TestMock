package com.bank.loan;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 贷款系统启动类
 * 
 * @author Bank System
 * @version 1.0
 */
@SpringBootApplication
@MapperScan("com.bank.loan.mapper")
public class LoanApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanApplication.class, args);
        System.out.println("========================================");
        System.out.println("  Loan System Started Successfully!");
        System.out.println("  Port: 8080");
        System.out.println("  API: http://localhost:8080/api/loan");
        System.out.println("========================================");
    }
}
