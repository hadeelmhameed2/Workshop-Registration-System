package patmal.workshops.student.impl.logic.manager;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.logic.repository.WorkshopRepository;
import patmal.workshops.student.impl.model.StudentImpl;

import java.util.ArrayList;
import java.util.List;

import static patmal.workshops.student.impl.logic.manager.Validation.rejected;
import static patmal.workshops.student.impl.logic.manager.Validation.requireNonNull;
import static patmal.workshops.student.impl.logic.manager.Validation.requireValidEmail;

/**
 * The rules for students: creating them (unique id, valid e-mail), finding them, and the
 * free students query.
 * <p>
 * Keeps no data: everything is read from and saved to the {@link WorkshopRepository}.
 */
@Component
public class StudentManager {

    private static final Logger LOGGER = LogManager.getLogger(StudentManager.class);

    private final WorkshopRepository repository;

    /**
     * @param repository where the students are stored
     */
    @Autowired
    public StudentManager(WorkshopRepository repository) {
        this.repository = repository;
        LOGGER.info("Bean created: StudentManager");
    }

    /**
     * Returns a defensive copy of all students.
     *
     * @return a list containing all students in the system, in creation order
     */
    public List<Student> getStudents() {
        return new ArrayList<>(repository.findAllStudents());
    }

    /**
     * Retrieves a student by ID.
     *
     * @param id the student ID
     * @return the student with the given ID, or null if not found
     */
    public Student getStudent(String id) {
        return repository.findStudentById(id).orElse(null);
    }

    /**
     * Creates and stores a new student.
     * The student is initially created as a free student (no team).
     *
     * @param id    the unique identifier for the student
     * @param name  the name of the student
     * @param email the email of the student
     * @return the created student
     * @throws NullPointerException     if id or name is null
     * @throws IllegalArgumentException if the email is invalid or null,
     *                                  or if a student with the given ID already exists
     */
    public Student createStudent(String id, String name, String email) {
        requireNonNull(LOGGER, id, "Student ID cannot be null");
        requireNonNull(LOGGER, name, "Student name cannot be null");
        requireValidEmail(LOGGER, email, "student '" + id + "'");

        if (repository.existsStudentById(id)) {
            throw rejected(LOGGER, "Student with ID '" + id + "' already exists");
        }

        StudentImpl student = new StudentImpl(id, name, email, null);
        repository.saveStudent(student);
        LOGGER.info("Created student '{}' ({})", id, name);
        return student;
    }

    /**
     * Returns all students who are not assigned to any team.
     * Returns an empty list if no free students exist.
     *
     * @return a defensive copy of the list of free students, in creation order
     */
    public List<Student> getFreeStudents() {
        List<Student> freeStudents = new ArrayList<>();
        for (StudentImpl student : repository.findAllStudents()) {
            if (student.getTeamName() == null) {
                freeStudents.add(student);
            }
        }
        return freeStudents;
    }
}
