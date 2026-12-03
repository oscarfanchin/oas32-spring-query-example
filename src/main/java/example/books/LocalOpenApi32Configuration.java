package example.books;

import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.TreeSet;
import java.util.regex.Pattern;

import io.swagger.v3.core.util.Json32;
import io.swagger.v3.core.util.Yaml32;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.SpecVersion;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.SpringDocCustomizers;
import org.springdoc.core.fn.RouterOperation;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.core.providers.SpringDocProviders;
import org.springdoc.core.service.AbstractRequestService;
import org.springdoc.core.service.GenericResponseService;
import org.springdoc.core.service.OpenAPIService;
import org.springdoc.core.service.OperationService;
import org.springdoc.webmvc.api.OpenApiWebMvcResource;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;
import tools.jackson.dataformat.yaml.YAMLWriteFeature;

@Configuration(proxyBeanMethods = false)
public class LocalOpenApi32Configuration {

    @Bean
    ObjectMapperProvider openApi32Writers(SpringDocConfigProperties properties) {
        return new ObjectMapperProvider(properties) {
            @Override
            public ObjectMapper jsonWriterMapper() {
                ObjectMapper mapper = Json32.mapper();
                return properties.isWriterWithOrderByKeys() ? sortOutput(mapper, properties) : mapper;
            }

            @Override
            public ObjectMapper yamlWriterMapper() {
                ObjectMapper mapper = ((YAMLMapper) Yaml32.mapper()).rebuild()
                        .disable(YAMLWriteFeature.USE_NATIVE_TYPE_ID)
                        .build();
                return properties.isWriterWithOrderByKeys() ? sortOutput(mapper, properties) : mapper;
            }
        };
    }

    @Bean
    OpenApiCustomizer openApi32Document() {
        return api -> {
            api.setOpenapi("3.2.0");
            api.setSpecVersion(SpecVersion.V32);
        };
    }

    @Bean
    OpenApiWebMvcResource openApi32MvcResource(
            ObjectFactory<OpenAPIService> openApiService,
            AbstractRequestService requests,
            GenericResponseService responses,
            OperationService operations,
            SpringDocConfigProperties properties,
            SpringDocProviders providers,
            SpringDocCustomizers customizers) {
        return new QueryAwareResource(
                openApiService, requests, responses, operations, properties, providers, customizers);
    }

    private static class QueryAwareResource extends OpenApiWebMvcResource {
        private static final Pattern PATH_VARIABLE = Pattern.compile("\\{(.*?)}");

        private final ThreadLocal<Generation> current = new ThreadLocal<>();

        QueryAwareResource(ObjectFactory<OpenAPIService> openApiService,
                           AbstractRequestService requests,
                           GenericResponseService responses,
                           OperationService operations,
                           SpringDocConfigProperties properties,
                           SpringDocProviders providers,
                           SpringDocCustomizers customizers) {
            super(openApiService, requests, responses, operations, properties, providers, customizers);
        }

        @Override
        protected void calculatePath(HandlerMethod handler, RouterOperation route, Locale locale, OpenAPI api) {
            Generation previous = current.get();
            current.set(new Generation(api));
            try {
                super.calculatePath(handler, route, locale, api);
            }
            finally {
                if (previous == null) {
                    current.remove();
                }
                else {
                    current.set(previous);
                }
            }
        }

        @Override
        protected RouterOperation customizeRouterOperation(RouterOperation route, HandlerMethod handler) {
            RouterOperation customized = super.customizeRouterOperation(route, handler);
            Generation generation = current.get();
            if (generation != null) {
                generation.path = PATH_VARIABLE.matcher(customized.getPath())
                        .replaceAll(match -> "{" + match.group(1).replace("*", "") + "}");
                // Match the request method order used by springdoc's calculatePath.
                generation.methods = new TreeSet<>(Arrays.asList(customized.getMethods())).iterator();
            }
            return customized;
        }

        @Override
        protected Operation customizeOperation(Operation operation, Components components, HandlerMethod handler) {
            Operation customized = super.customizeOperation(operation, components, handler);
            Generation generation = current.get();
            if (generation != null && generation.methods.hasNext()
                    && generation.methods.next() == RequestMethod.QUERY) {
                generation.api.getPaths()
                        .computeIfAbsent(generation.path, path -> new PathItem())
                        .setQuery(customized);
            }
            return customized;
        }
    }

    private static final class Generation {
        final OpenAPI api;
        String path;
        Iterator<RequestMethod> methods;

        Generation(OpenAPI api) {
            this.api = api;
        }
    }
}
