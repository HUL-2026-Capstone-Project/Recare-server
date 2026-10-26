package com.recare.config

import io.swagger.v3.oas.models.OpenAPI
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.core.type.filter.RegexPatternTypeFilter
import org.springframework.stereotype.Component
import java.util.regex.Pattern
import kotlin.reflect.full.primaryConstructor

/**
 * 스웨거 스키마에 Kotlin 널 여부를 반영한다.
 *
 * swagger-core 는 Kotlin 의 `String` / `String?` 차이를 모른다. 그대로 두면 모든 필드가 선택값으로 보여
 * 앱이 전부 null 방어를 해야 한다. DTO 의 주 생성자를 읽어
 * **null 이 될 수 없고 기본값도 없는 필드**만 required 로 표시한다.
 * - 응답: required = 항상 값이 있음
 * - 요청: required = 반드시 보내야 함 (기본값이 있는 필드는 생략 가능하므로 제외)
 */
@Component
class KotlinRequiredFieldsCustomizer : OpenApiCustomizer {

    private val dtoClasses: Map<String, Class<*>> by lazy {
        val scanner = object : ClassPathScanningCandidateComponentProvider(false) {
            override fun isCandidateComponent(beanDefinition: AnnotatedBeanDefinition) = beanDefinition.metadata.isIndependent
        }
        scanner.addIncludeFilter(RegexPatternTypeFilter(Pattern.compile("com\\.recare\\..*\\.dto\\..*")))
        scanner.findCandidateComponents("com.recare")
            .mapNotNull { runCatching { Class.forName(it.beanClassName) }.getOrNull() }
            .associateBy { it.simpleName }
    }

    override fun customise(openApi: OpenAPI) {
        openApi.components?.schemas?.forEach { (name, schema) ->
            val type = dtoClasses[name] ?: return@forEach
            val properties = schema.properties?.keys ?: return@forEach
            val constructor = runCatching { type.kotlin.primaryConstructor }.getOrNull() ?: return@forEach
            val required = constructor.parameters
                .filter { !it.type.isMarkedNullable && !it.isOptional && it.name in properties }
                .mapNotNull { it.name }
            schema.required = required.ifEmpty { null }
        }
    }
}
