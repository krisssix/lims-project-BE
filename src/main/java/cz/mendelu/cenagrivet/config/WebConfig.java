package cz.mendelu.cenagrivet.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig {

    private final FileStorageProperties fileStorageProperties;

    public WebConfig(FileStorageProperties fileStorageProperties) {
        this.fileStorageProperties = fileStorageProperties;
    }

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins("http://localhost:3000", "http://localhost:9999",
                                "https://databrain.vystuduj.to", "https://databrain.spatialhub.cz")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH")
                        .allowCredentials(true);
            }

            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String uploadPath = fileStorageProperties.getPath();
                // Normalize path for file: URL
                if (!uploadPath.startsWith("/")) {
                    uploadPath = "/" + uploadPath.replace("\\", "/");
                }
                registry.addResourceHandler(fileStorageProperties.getBaseUrl() + "/**")
                        .addResourceLocations("file:" + uploadPath + "/");
            }
        };
    }
}