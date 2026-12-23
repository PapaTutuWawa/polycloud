package me.polynom.polycloud.plugins

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory
import org.springframework.boot.convert.ApplicationConversionService
import org.springframework.stereotype.Component
import org.springframework.web.accept.ContentNegotiationManager
import org.springframework.web.bind.support.ConfigurableWebBindingInitializer
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.ModelAndView
import org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

/**
 * Serves the controllers of plugin contexts through core's DispatcherServlet.
 *
 * Each plugin gets its own handler mapping, adapter and exception resolver, configured like core's but
 * seeing only the plugin's beans, so a plugin's controller advice and converters apply to its own
 * controllers only. Core reaches them through fixed delegating beans, since the DispatcherServlet may
 * collect its strategies before plugins start.
 */
@Component
class PluginMvc(
    private val coreBeanFactory: ConfigurableListableBeanFactory,
    @Qualifier("requestMappingHandlerMapping") private val coreMapping: RequestMappingHandlerMapping,
    @Qualifier("requestMappingHandlerAdapter") private val coreAdapter: RequestMappingHandlerAdapter,
    @Qualifier("mvcContentNegotiationManager") private val contentNegotiationManager: ContentNegotiationManager,
) : PluginContextListener {
    class PluginWeb(
        val mapping: RequestMappingHandlerMapping,
        val adapter: RequestMappingHandlerAdapter,
        val exceptionResolver: ExceptionHandlerExceptionResolver,
    )

    @Volatile
    private var started: List<PluginWeb> = emptyList()

    val plugins: List<PluginWeb>
        get() = started

    override fun pluginStarted(plugin: PluginContext) {
        val context = plugin.context
        val classLoader = plugin.plugin.classLoader

        val mapping =
            RequestMappingHandlerMapping().apply {
                patternParser = coreMapping.patternParser
                setContentNegotiationManager(contentNegotiationManager)
                setEmbeddedValueResolver(context.beanFactory::resolveEmbeddedValue)
                applicationContext = context
                afterPropertiesSet()
            }

        val adapter =
            PluginHandlerAdapter(classLoader).apply {
                messageConverters = coreAdapter.messageConverters
                setContentNegotiationManager(contentNegotiationManager)
                customArgumentResolvers = coreAdapter.customArgumentResolvers
                customReturnValueHandlers = coreAdapter.customReturnValueHandlers
                webBindingInitializer = bindingInitializer(context.beanFactory)
                setBeanFactory(context.beanFactory)
                applicationContext = context
                afterPropertiesSet()
            }

        val exceptionResolver =
            PluginExceptionResolver(classLoader).apply {
                messageConverters = coreAdapter.messageConverters
                setContentNegotiationManager(contentNegotiationManager)
                applicationContext = context
                afterPropertiesSet()
            }

        started = started + PluginWeb(mapping, adapter, exceptionResolver)
    }

    private fun bindingInitializer(pluginBeanFactory: ConfigurableListableBeanFactory): ConfigurableWebBindingInitializer {
        val core = coreAdapter.webBindingInitializer as? ConfigurableWebBindingInitializer
        val conversionService = ApplicationConversionService()
        ApplicationConversionService.addBeans(conversionService, coreBeanFactory)
        ApplicationConversionService.addBeans(conversionService, pluginBeanFactory)
        return ConfigurableWebBindingInitializer().apply {
            this.conversionService = conversionService
            validator = core?.validator
            messageCodesResolver = core?.messageCodesResolver
        }
    }

    override fun pluginsStopped() {
        started = emptyList()
    }

    private class PluginHandlerAdapter(
        private val classLoader: ClassLoader,
    ) : RequestMappingHandlerAdapter() {
        override fun supportsInternal(handlerMethod: HandlerMethod) = handlerMethod.beanType.classLoader === classLoader

        override fun handleInternal(
            request: HttpServletRequest,
            response: HttpServletResponse,
            handlerMethod: HandlerMethod,
        ): ModelAndView? = withContextClassLoader(classLoader) { super.handleInternal(request, response, handlerMethod) }
    }

    private class PluginExceptionResolver(
        private val classLoader: ClassLoader,
    ) : ExceptionHandlerExceptionResolver() {
        override fun shouldApplyTo(
            request: HttpServletRequest,
            handler: Any?,
        ) = handler is HandlerMethod && handler.beanType.classLoader === classLoader
    }
}
