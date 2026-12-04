package com.ipp.ippserver.config

import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.util.concurrent.Executors

@Configuration
class PdfConfig {

    @Bean(destroyMethod = "close")
    fun pdfDispatcher(): ExecutorCoroutineDispatcher {
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 6)

        return Executors.newFixedThreadPool(threads) { r ->
            Thread(r, "pdf-worker").apply { isDaemon = true }
        }.asCoroutineDispatcher()
    }

    @Bean
    fun pdfSemaphore(): Semaphore = Semaphore(permits = 2)
}