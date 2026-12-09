package com.accounting.template;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication
@EnableMongoRepositories(basePackages = "com.accounting.template.repository")
public class AccountingTemplateApplication {
    public static void main(String[] args) {
        SpringApplication.run(AccountingTemplateApplication.class, args);
    }
}
