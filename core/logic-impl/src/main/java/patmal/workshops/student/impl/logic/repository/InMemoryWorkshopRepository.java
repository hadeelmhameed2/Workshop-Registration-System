package patmal.workshops.student.impl.logic.repository;

import jakarta.annotation.PreDestroy;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Repository;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Implementation of {@link WorkshopRepository} that keeps the data in memory.
 * <p>
 * The data lives in LinkedHashMaps (one per kind of object, keyed by id), so find-all lists the
 * objects in insertion order. The maps and the id counters are instance fields, never static:
 * every instance is an independent, empty store, and nothing is shared between two systems.
 * <p>
 * The objects themselves are stored, not copies, so a change made through a setter on a found
 * object is visible immediately; saving it again simply stores the same object.
 * <p>
 * Ids are numbered as in EX2: workshops and teams each start at 1 and go up by one for every
 * id handed out.
 * <p>
 * Not thread-safe, like the rest of the system.
 */
@Repository
public class InMemoryWorkshopRepository implements WorkshopRepository {

    private static final Logger LOGGER = LogManager.getLogger(InMemoryWorkshopRepository.class);

    private final Map<String, InstructorImpl> instructors = new LinkedHashMap<>();
    private final Map<String, StudentImpl> students = new LinkedHashMap<>();
    private final Map<Integer, WorkshopImpl> workshops = new LinkedHashMap<>();
    private final Map<Integer, TeamImpl> teams = new LinkedHashMap<>();

    private int workshopIdCounter = 1;
    private int teamIdCounter = 1;

    /** Creates an empty store: no objects, and both id counters at 1. */
    public InMemoryWorkshopRepository() {
        LOGGER.info("Bean created: InMemoryWorkshopRepository");
    }

    /**
     * Called by Spring when the container closes (at the end of the try-with-resources in Main, or
     * by the shutdown hook that the bridge registers): logs what the system held at that moment.
     * The data itself is in memory only, so it is gone with the container.
     */
    @PreDestroy
    void logSummaryOnClose() {
        LOGGER.info("Container closing: the system held {} students, {} teams and {} workshops",
                students.size(), teams.size(), workshops.size());
    }

    // ---------------------------------------------------------------- instructors

    @Override
    public void saveInstructor(InstructorImpl instructor) {
        Objects.requireNonNull(instructor, "Instructor cannot be null");
        instructors.put(instructor.getId(), instructor);
    }

    @Override
    public Optional<InstructorImpl> findInstructorById(String id) {
        return Optional.ofNullable(instructors.get(id));
    }

    @Override
    public List<InstructorImpl> findAllInstructors() {
        return List.copyOf(instructors.values());
    }

    @Override
    public boolean existsInstructorById(String id) {
        return id != null && instructors.containsKey(id);
    }

    // ---------------------------------------------------------------- students

    @Override
    public void saveStudent(StudentImpl student) {
        Objects.requireNonNull(student, "Student cannot be null");
        students.put(student.getId(), student);
    }

    @Override
    public Optional<StudentImpl> findStudentById(String id) {
        return Optional.ofNullable(students.get(id));
    }

    @Override
    public List<StudentImpl> findAllStudents() {
        return List.copyOf(students.values());
    }

    @Override
    public boolean existsStudentById(String id) {
        return id != null && students.containsKey(id);
    }

    // ---------------------------------------------------------------- workshops

    @Override
    public void saveWorkshop(WorkshopImpl workshop) {
        Objects.requireNonNull(workshop, "Workshop cannot be null");
        workshops.put(workshop.getId(), workshop);
    }

    @Override
    public Optional<WorkshopImpl> findWorkshopById(Integer id) {
        return Optional.ofNullable(workshops.get(id));
    }

    @Override
    public List<WorkshopImpl> findAllWorkshops() {
        return List.copyOf(workshops.values());
    }

    @Override
    public boolean existsWorkshopById(Integer id) {
        return id != null && workshops.containsKey(id);
    }

    // ---------------------------------------------------------------- teams

    @Override
    public void saveTeam(TeamImpl team) {
        Objects.requireNonNull(team, "Team cannot be null");
        teams.put(team.getId(), team);
    }

    @Override
    public Optional<TeamImpl> findTeamById(Integer id) {
        return Optional.ofNullable(teams.get(id));
    }

    @Override
    public List<TeamImpl> findAllTeams() {
        return List.copyOf(teams.values());
    }

    @Override
    public boolean existsTeamById(Integer id) {
        return id != null && teams.containsKey(id);
    }

    // ---------------------------------------------------------------- ids

    @Override
    public int nextWorkshopId() {
        return workshopIdCounter++;
    }

    @Override
    public int nextTeamId() {
        return teamIdCounter++;
    }
}
