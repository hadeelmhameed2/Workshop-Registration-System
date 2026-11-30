package patmal.workshops.student.impl.logic.manager;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.logic.repository.WorkshopRepository;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.List;

import static patmal.workshops.student.impl.logic.manager.Validation.rejected;
import static patmal.workshops.student.impl.logic.manager.Validation.requireNonNull;

/**
 * The rules for workshops: creating them, finding them, and associating a workshop with an
 * instructor (both sides of the relation are kept consistent).
 * <p>
 * Keeps no data: everything is read from and saved to the {@link WorkshopRepository}.
 */
@Component
public class WorkshopManager {

    private static final Logger LOGGER = LogManager.getLogger(WorkshopManager.class);

    private final WorkshopRepository repository;
    private final InstructorManager instructorManager;

    /**
     * @param repository        where the workshops (and their instructors) are stored
     * @param instructorManager resolves the instructor of an association
     */
    @Autowired
    public WorkshopManager(WorkshopRepository repository, InstructorManager instructorManager) {
        this.repository = repository;
        this.instructorManager = instructorManager;
        LOGGER.info("Bean created: WorkshopManager");
    }

    /**
     * Returns a defensive copy of all workshops.
     *
     * @return a list containing all workshops in the system, in creation order
     */
    public List<Workshop> getWorkshops() {
        return new ArrayList<>(repository.findAllWorkshops());
    }

    /**
     * Retrieves a workshop by ID.
     *
     * @param id the workshop ID
     * @return the workshop with the given ID, or null if not found
     */
    public Workshop getWorkshop(Integer id) {
        return repository.findWorkshopById(id).orElse(null);
    }

    /**
     * Creates and stores a new workshop, with the next workshop id of the repository.
     *
     * @param name        the name of the workshop
     * @param description the description of the workshop
     * @return the created workshop
     * @throws NullPointerException if name or description is null
     */
    public Workshop createWorkshop(String name, String description) {
        requireNonNull(LOGGER, name, "Workshop name cannot be null");
        requireNonNull(LOGGER, description, "Workshop description cannot be null");

        // All validation passed: only now an id is used up
        Integer workshopId = repository.nextWorkshopId();

        WorkshopImpl workshop = new WorkshopImpl(workshopId, name, description, null);
        repository.saveWorkshop(workshop);
        LOGGER.info("Created workshop {} ({})", workshopId, name);
        return workshop;
    }

    /**
     * Associates a workshop with an instructor by updating both sides of the relationship.
     * Sets the instructor on the workshop and adds the workshop to the instructor's list.
     * If the workshop was already taught by another instructor, it is removed from that
     * instructor's list, so both sides of the relation stay consistent.
     *
     * @param instructor the instructor to associate
     * @param workshop   the workshop to associate
     * @throws NullPointerException     if instructor or workshop is null
     * @throws IllegalArgumentException if instructor or workshop is not registered in this system
     */
    public void associateWorkshopWithInstructor(Instructor instructor, Workshop workshop) {
        InstructorImpl newInstructor = instructorManager.requireRegistered(instructor);
        WorkshopImpl registeredWorkshop = requireRegistered(workshop);

        Instructor previousInstructor = registeredWorkshop.getInstructor();
        if (previousInstructor == null) {
            LOGGER.info("Associated workshop {} with instructor '{}'", registeredWorkshop.getId(), newInstructor.getId());
        } else if (previousInstructor.getId().equals(newInstructor.getId())) {
            // Already associated: nothing to move, and the instructor's workshops keep their order
            LOGGER.info("Workshop {} is already associated with instructor '{}'",
                    registeredWorkshop.getId(), newInstructor.getId());
        } else {
            repository.findInstructorById(previousInstructor.getId()).ifPresent(previous -> {
                previous.removeWorkshop(registeredWorkshop);
                repository.saveInstructor(previous);
            });
            LOGGER.info("Moved workshop {} from instructor '{}' to instructor '{}'",
                    registeredWorkshop.getId(), previousInstructor.getId(), newInstructor.getId());
        }

        registeredWorkshop.setInstructor(newInstructor);
        newInstructor.addWorkshop(registeredWorkshop);
        repository.saveWorkshop(registeredWorkshop);
        repository.saveInstructor(newInstructor);
    }

    /**
     * Resolves the given workshop to the object stored in the repository (matched by id),
     * so that the caller can use or change it.
     *
     * @param workshop the workshop, as received through the API
     * @return the stored workshop with the same id
     * @throws NullPointerException     if workshop is null
     * @throws IllegalArgumentException if no workshop with its id is registered
     */
    public WorkshopImpl requireRegistered(Workshop workshop) {
        requireNonNull(LOGGER, workshop, "Workshop cannot be null");
        return repository.findWorkshopById(workshop.getId())
                .orElseThrow(() -> rejected(LOGGER, "Workshop with ID '" + workshop.getId() + "' does not exist"));
    }
}
