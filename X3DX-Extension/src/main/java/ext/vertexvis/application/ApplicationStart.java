package ext.vertexvis.application;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "ext.vertexvis")
public class ApplicationStart extends SpringBootServletInitializer {
	 @Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
	        return builder.sources(ApplicationStart.class);
	}

	 public static void main(String[] args) {
		// logger.debug("Hello World");
	        SpringApplication.run(ApplicationStart.class, args);
	 }
	 
	
}
