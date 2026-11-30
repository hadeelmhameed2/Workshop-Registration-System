package patmal.workshops.student.impl;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.student.impl.logic.WorkshopConfig;

/**
 * The bridge between code that knows only the API (such as the workshop tester) and the
 * Spring-based implementation: {@link #create()} returns a ready {@link WorkshopSystem}, and the
 * caller never sees a Spring type.
 * <p>
 * <b>A new container for every call.</b> Each call starts a new
 * {@link AnnotationConfigApplicationContext} from {@link WorkshopConfig}, so every system it
 * returns has its own beans and its own repository: an empty system whose workshop and team ids
 * start at 1, independent of every other system. Nothing static holds a system or its data.
 * <p>
 * <b>Why the container is not closed here.</b> The system lives inside the container: closing it
 * destroys the beans (and runs their {@code @PreDestroy} methods), so it must stay open as long as
 * the caller uses the system. The factory cannot know when that ends, and the API offers the
 * caller no way to close it. Instead, {@link AnnotationConfigApplicationContext#registerShutdownHook()}
 * registers a JVM shutdown hook that closes the container when the JVM exits, normally or through
 * {@code System.exit}, so the beans are always destroyed in an orderly way.
 * <p>
 * Each container therefore stays in memory until the JVM exits. That suits the intended use
 * (a test run or one application run, creating a limited number of systems).
 */
public final class WorkshopSystemFactory {

    private WorkshopSystemFactory() {
    }

    /**
     * Starts a new Spring container and returns the workshop system it holds.
     *
     * @return a new, empty, independent workshop system
     */
    public static WorkshopSystem create() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopConfig.class);
        context.registerShutdownHook();
        return context.getBean(WorkshopSystem.class);
    }
}
