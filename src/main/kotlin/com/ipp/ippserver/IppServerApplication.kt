package com.ipp.ippserver

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class IppServerApplication

fun main(args: Array<String>) {
    runApplication<IppServerApplication>(*args)
}
