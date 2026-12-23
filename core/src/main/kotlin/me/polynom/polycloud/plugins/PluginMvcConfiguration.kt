package me.polynom.polycloud.plugins

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.HandlerAdapter
import org.springframework.web.servlet.HandlerExceptionResolver
import org.springframework.web.servlet.ModelAndView
import org.springframework.web.servlet.mvc.method.RequestMappingInfo
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

@Configuration(proxyBeanMethods = false)
class PluginMvcConfiguration {
    @Bean
    fun pluginHandlerMapping(mvc: PluginMvc) = PluginHandlerMapping(mvc)

    @Bean
    fun pluginHandlerAdapter(mvc: PluginMvc) = PluginHandlerAdapter(mvc)

    @Bean
    fun pluginHandlerExceptionResolver(mvc: PluginMvc) = PluginHandlerExceptionResolver(mvc)
}

// A RequestMappingHandlerMapping only so that springdoc, which lists all of them, documents plugin endpoints.
class PluginHandlerMapping(
    private val mvc: PluginMvc,
) : RequestMappingHandlerMapping() {
    init {
        // After core's own request mappings (order 0), before static resources.
        order = 1
    }

    override fun isHandler(beanType: Class<*>) = false

    override fun getHandlerInternal(request: HttpServletRequest): HandlerMethod? =
        mvc.plugins.firstNotNullOfOrNull { it.mapping.getHandler(request)?.handler as HandlerMethod? }

    override fun getHandlerMethods(): Map<RequestMappingInfo, HandlerMethod> =
        mvc.plugins.fold(emptyMap()) { methods, plugin -> methods + plugin.mapping.handlerMethods }
}

class PluginHandlerAdapter(
    private val mvc: PluginMvc,
) : HandlerAdapter,
    Ordered {
    // Ahead of core's adapter, which would accept any handler method.
    override fun getOrder() = 0

    override fun supports(handler: Any) = adapterFor(handler) != null

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
    ): ModelAndView? = adapterFor(handler)!!.handle(request, response, handler)

    private fun adapterFor(handler: Any) = mvc.plugins.firstOrNull { it.adapter.supports(handler) }?.adapter
}

class PluginHandlerExceptionResolver(
    private val mvc: PluginMvc,
) : HandlerExceptionResolver,
    Ordered {
    // Ahead of core's resolvers, so plugin @ExceptionHandlers win.
    override fun getOrder() = Ordered.HIGHEST_PRECEDENCE + 1

    override fun resolveException(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any?,
        ex: Exception,
    ): ModelAndView? = mvc.plugins.firstNotNullOfOrNull { it.exceptionResolver.resolveException(request, response, handler, ex) }
}
