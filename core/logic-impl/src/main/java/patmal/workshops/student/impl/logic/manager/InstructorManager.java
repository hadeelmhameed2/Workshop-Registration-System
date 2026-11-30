package patmal.workshops.student.impl.logic.manager;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.student.impl.logic.repository.WorkshopRepository;
import patmal.workshops.student.impl.model.InstructorImpl;

import java.util.ArrayList;
import java.util.List;

import static patmal.workshops.student.impl.logic.manager.Validation.rejected;
import static patmal.workshops.student.impl.logic.manager.Validation.requireNonNull;
import static patmal.workshops.student.impl.logic.manager.Validation.requireValidEmail;

/**
 * The rules for instructors: creating them (unique id, valid e-mail) and finding them.
 * <p>
 * Keeps no data: everything is read from and saved to the {@link WorkshopRepository}.
 */
@Component
public class InstructorManager {

    private static final Logger LOGGER = LogManager.getLogger(InstructorManager.class);

    private final WorkshopRepository repository;

    /**
     * @param repository where the instructors are stored
     */
    @Autowired
    public InstructorManager(WorkshopRepository repository) {
        this.repository = repository;
        LOGGER.info("Bean created: InstructorManager");
    }

    /**
     * Returns a defensive copy of all instructors.
     *
     * @return a list containing all instructors in the system, in creation order
     */
    public List<Instructor> getInstructors() {
        return new ArrayList<>(repository.findAllInstructors());
    }

    /**
     * Retrieves an instructor by ID.
     *
     * @param id the instructor ID
     * @return the instructor with the given ID, or null if not found
     */
    public Instructor getInstructor(String id) {
        return repository.findInstructorById(id).orElse(null);
    }

    /**
     * Creates and stores a new instructor.
     *
     * @param id    the unique identifier for the instructor
     * @param name  the name of the instructor
     * @param email the email of the instructor
     * @return the created instructor
     * @throws NullPointerException     if id or name is null
     * @throws IllegalArgumentException if the email is invalid or null,
     *                                  or if an instructor with the given ID already exists
     */
    public Instructor createInstructor(String id, String name, String email) {
        requireNonNull(LOGGER, id, "Instructor ID cannot be null");
        requireNonNull(LOGGER, name, "Instructor name cannot be null");
        requireValidEmail(LOGGER, email, "instructor '" + id + "'");

        if (repository.existsInstructorById(id)) {
            throw rejected(LOGGER, "Instructor with ID '" + id + "' already exists");
        }

        InstructorImpl instructor = new InstructorImpl(id, name, email, new ArrayList<>());
        repository.saveInstructor(instructor);
        LOGGER.info("Created instructor '{}' ({})", id, name);
        return instructor;
    }

    /**
     * Resolves the given instructor to the object stored in the repository (matched by id),
     * so that the caller can change it.
     *
     * @param instructor the instructor, as received through the API
     * @return the stored instructor with the same id
     * @throws NullPointerException     if instructor is null
     * @throws IllegalArgumentException if no instructor with its id is registered
     */
    public InstructorImpl requireRegistered(Instructor instructor) {
        requireNonNull(LOGGER, instructor, "Instructor cannot be null");
        return repository.findInstructorById(instructor.getId())
                .orElseThrow(() -> rejected(LOGGER, "Instructor with ID '" + instructor.getId() + "' does not exist"));
    }
}
