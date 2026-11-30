package patmal.workshops.student.impl.logic.repository;

import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;
import java.util.List;
import java.util.Optional;

/**
 * The single place that stores and finds the data of the system: instructors, students,
 * workshops and teams. It also hands out the ids of workshops and teams.
 * <p>
 * The managers keep no data of their own and depend on this interface only, so the storage
 * can be replaced (for example by a database) without changing them. For that reason the
 * interface exposes no maps or other in-memory details.
 * <p>
 * Conventions for every kind of object:
 * <ul>
 *   <li>{@code save...} stores the object under its id. If an object with the same id is
 *       already stored, it is replaced and keeps its place in the find-all order. The caller
 *       checks with {@code exists...ById} first when a duplicate id must be rejected.
 *       After changing an object that was found here (for example setting a student's team),
 *       the caller saves it again, so that an implementation that does not keep the objects
 *       themselves stores the change too.</li>
 *   <li>{@code find...ById} returns an empty Optional when nothing is stored under the id,
 *       including when the id is null.</li>
 *   <li>{@code findAll...} returns an unmodifiable list, in insertion order (the order in
 *       which the objects were first saved). It is empty, never null, when nothing is stored.</li>
 *   <li>{@code exists...ById} returns false for a null id.</li>
 * </ul>
 * The impl types are used (not the API interfaces) because the managers modify the objects
 * through their setters.
 */
public interface WorkshopRepository {

    // ---------------------------------------------------------------- instructors

    /**
     * Stores an instructor under its id, replacing any instructor stored under the same id.
     *
     * @param instructor the instructor to store
     * @throws NullPointerException if instructor is null
     */
    void saveInstructor(InstructorImpl instructor);

    /**
     * Finds an instructor by id.
     *
     * @param id the instructor id
     * @return the instructor, or an empty Optional if none is stored under the id (or id is null)
     */
    Optional<InstructorImpl> findInstructorById(String id);

    /**
     * Returns all instructors.
     *
     * @return an unmodifiable list of all instructors, in insertion order
     */
    List<InstructorImpl> findAllInstructors();

    /**
     * Tells whether an instructor is stored under the given id.
     *
     * @param id the instructor id
     * @return true if an instructor with this id is stored, false otherwise (or if id is null)
     */
    boolean existsInstructorById(String id);

    // ---------------------------------------------------------------- students

    /**
     * Stores a student under its id, replacing any student stored under the same id.
     *
     * @param student the student to store
     * @throws NullPointerException if student is null
     */
    void saveStudent(StudentImpl student);

    /**
     * Finds a student by id.
     *
     * @param id the student id
     * @return the student, or an empty Optional if none is stored under the id (or id is null)
     */
    Optional<StudentImpl> findStudentById(String id);

    /**
     * Returns all students.
     *
     * @return an unmodifiable list of all students, in insertion order
     */
    List<StudentImpl> findAllStudents();

    /**
     * Tells whether a student is stored under the given id.
     *
     * @param id the student id
     * @return true if a student with this id is stored, false otherwise (or if id is null)
     */
    boolean existsStudentById(String id);

    // ---------------------------------------------------------------- workshops

    /**
     * Stores a workshop under its id, replacing any workshop stored under the same id.
     * The id normally comes from {@link #nextWorkshopId()}.
     *
     * @param workshop the workshop to store
     * @throws NullPointerException if workshop is null
     */
    void saveWorkshop(WorkshopImpl workshop);

    /**
     * Finds a workshop by id.
     *
     * @param id the workshop id
     * @return the workshop, or an empty Optional if none is stored under the id (or id is null)
     */
    Optional<WorkshopImpl> findWorkshopById(Integer id);

    /**
     * Returns all workshops.
     *
     * @return an unmodifiable list of all workshops, in insertion order
     */
    List<WorkshopImpl> findAllWorkshops();

    /**
     * Tells whether a workshop is stored under the given id.
     *
     * @param id the workshop id
     * @return true if a workshop with this id is stored, false otherwise (or if id is null)
     */
    boolean existsWorkshopById(Integer id);

    // ---------------------------------------------------------------- teams

    /**
     * Stores a team under its id, replacing any team stored under the same id.
     * The id normally comes from {@link #nextTeamId()}.
     *
     * @param team the team to store
     * @throws NullPointerException if team is null
     */
    void saveTeam(TeamImpl team);

    /**
     * Finds a team by id.
     *
     * @param id the team id
     * @return the team, or an empty Optional if none is stored under the id (or id is null)
     */
    Optional<TeamImpl> findTeamById(Integer id);

    /**
     * Returns all teams.
     *
     * @return an unmodifiable list of all teams, in insertion order
     */
    List<TeamImpl> findAllTeams();

    /**
     * Tells whether a team is stored under the given id.
     *
     * @param id the team id
     * @return true if a team with this id is stored, false otherwise (or if id is null)
     */
    boolean existsTeamById(Integer id);

    // ---------------------------------------------------------------- ids

    /**
     * Hands out the id for a new workshop: 1 for the first workshop, then 2, 3, ...
     * Every call uses up the returned id, even if no workshop is saved with it.
     * <p>
     * The caller must call this method only after all validation of the operation has passed,
     * because a rejected operation must not use up an id.
     *
     * @return the next workshop id
     */
    int nextWorkshopId();

    /**
     * Hands out the id for a new team: 1 for the first team, then 2, 3, ...
     * Every call uses up the returned id, even if no team is saved with it.
     * <p>
     * The caller must call this method only after all validation of the operation has passed
     * (for example: the workshop exists and every member exists and is free), because a
     * rejected operation must not use up an id.
     *
     * @return the next team id
     */
    int nextTeamId();
}
