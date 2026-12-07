package com.thanhnh.smartinventory.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smartInventoryOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FastKho API")
                        .description("FastKho WMS — auth, inbound, inventory, transfers, outbound, returns, cycle count")
                        .version("v1"))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addParameters("warehouseIdHeader", new Parameter()
                                .in("header")
                                .name("X-Warehouse-Id")
                                .required(false)
                                .description("Active warehouse context for scoped APIs")));
    }
}
