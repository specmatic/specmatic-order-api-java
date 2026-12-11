package com.store.config

import com.store.model.DB
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = ["environment"], havingValue = "test")
class TestDatabaseConfig {
    @Bean
    fun seedTestDatabase() = ApplicationRunner { DB.resetDB() }
}
