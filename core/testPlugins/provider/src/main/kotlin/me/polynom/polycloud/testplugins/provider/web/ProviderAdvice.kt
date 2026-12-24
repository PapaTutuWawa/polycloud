package me.polynom.polycloud.testplugins.provider.web

import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.convert.converter.Converter
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ProviderAdvice {
    @ModelAttribute
    fun markResponse(response: HttpServletResponse) {
        response.setHeader("X-Provider", "yes")
    }

    @ExceptionHandler(ProviderException::class)
    fun handleProviderException(e: ProviderException): ResponseEntity<String> = ResponseEntity.status(HttpStatus.CONFLICT).body(e.message)
}

@Component
class ShoutConverter : Converter<String, Shout> {
    override fun convert(source: String) = Shout(source.uppercase())
}
