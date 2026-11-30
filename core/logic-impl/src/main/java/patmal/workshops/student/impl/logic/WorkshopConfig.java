package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * The Spring configuration of the workshop system: a container started from this class holds
 * one complete, independent system.
 * <p>
 * The beans are found by component scanning of this package and its sub-packages, which are
 * exactly the logic layers:
 * <ul>
 *   <li>{@code ...logic}: the facade {@link WorkshopSystemImpl}</li>
 *   <li>{@code ...logic.manager}: the managers, one per area</li>
 *   <li>{@code ...logic.repository}: the repository that stores the data</li>
 * </ul>
 * The model classes ({@code ...impl.model}) and the bridge ({@code ...impl.WorkshopSystemFactory})
 * are outside this package, so they are never scanned: the model objects stay plain objects.
 * <p>
 * The package is given through {@code basePackageClasses} rather than as a string, so a rename
 * of the package is caught by the compiler.
 * <p>
 * The settings of the system (the team size and the number of students per instructor) are read
 * from {@code application.properties} on the class path, and injected with {@code @Value}.
 * <p>
 * {@code proxyBeanMethods = false}: this class declares no {@code @Bean} methods, so Spring does
 * not need to generate a proxy subclass for it.
 */
@Configuration(proxyBeanMethods = false)
@ComponentScan(basePackageClasses = WorkshopConfig.class)
@PropertySource("classpath:application.properties")
public class WorkshopConfig {

    private static final Logger LOGGER = LogManager.getLogger(WorkshopConfig.class);

    /** Logs the start of the configuration, before the other beans are created. */
    public WorkshopConfig() {
        LOGGER.info("Bean created: WorkshopConfig");
    }
}
