package com.recare

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class RecareApplication

fun main(args: Array<String>) {
    runApplication<RecareApplication>(*args)
}
