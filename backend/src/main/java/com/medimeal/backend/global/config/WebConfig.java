package com.medimeal.backend.global.config;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final Path profileImageDirectory;

	public WebConfig(@Value("${medimeal.profile-image-dir:uploads/profile-images}") String profileImageDirectory) {
		this.profileImageDirectory = Path.of(profileImageDirectory).toAbsolutePath().normalize();
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		String resourceLocation = profileImageDirectory.toUri().toString();
		if (!resourceLocation.endsWith("/"))
			resourceLocation += "/";
		registry.addResourceHandler("/uploads/profile-images/**").addResourceLocations(resourceLocation)
				.setCachePeriod(3600);
	}
}
