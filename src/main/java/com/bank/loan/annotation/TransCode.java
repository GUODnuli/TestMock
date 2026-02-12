package com.bank.loan.annotation;

import java.lang.annotation.*;

/**
 * 交易代码注解
 * 用于标识UCC层入口方法对应的交易代码
 * 
 * @author Bank System
 * @version 1.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface TransCode {
    
    /**
     * 交易代码
     * 如：LN_LOAN_APPLY, LN_LOAN_QUERY, CR_CREDIT_QUERY
     */
    String value();
    
    /**
     * 交易名称
     */
    String name() default "";
    
    /**
     * 版本号
     */
    String version() default "v1";
    
    /**
     * 是否需要认证
     */
    boolean requireAuth() default true;
    
    /**
     * 超时时间（秒）
     */
    int timeout() default 30;
}
