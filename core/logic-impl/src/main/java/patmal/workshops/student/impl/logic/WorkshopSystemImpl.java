package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.logic.manager.ExportManager;
import patmal.workshops.student.impl.logic.manager.ImportManager;
import patmal.workshops.student.impl.logic.manager.InstructorManager;
import patmal.workshops.student.impl.logic.manager.StudentManager;
import patmal.workshops.student.impl.logic.manager.TeamManager;
import patmal.workshops.student.impl.logic.manager.WorkshopManager;

import java.io.File;
import java.util.List;

/**
 * Implementation of the WorkshopSystem interface: the facade of the logic layer.
 * <p>
 * It holds no rules and no data. Every method only delegates to the manager of its area:
 * <ul>
 *   <li>{@link InstructorManager}: instructors</li>
 *   <li>{@link StudentManager}: students and the free students</li>
 *   <li>{@link WorkshopManager}: workshops and their association with an instructor</li>
 *   <li>{@link TeamManager}: teams, and the students of a workshop or of an instructor</li>
 *   <li>{@link ExportManager}: the three JSON exports</li>
 *   <li>{@link ImportManager}: the CSV import of students</li>
 * </ul>
 * The rules are in the managers, and the data in the
 * {@link patmal.workshops.student.impl.logic.repository.WorkshopRepository}.
 * The managers are injected by Spring.
 */
@Component
public class WorkshopSystemImpl implements WorkshopSystem {

    private static final Logger LOGGER = LogManager.getLogger(WorkshopSystemImpl.class);

    private final InstructorManager instructorManager;
    private final StudentManager studentManager;
    private final WorkshopManager workshopManager;
    private final TeamManager teamManager;
    private final ExportManager exportManager;
    private final ImportManager importManager;

    /**
     * @param instructorManager the rules for instructors
     * @param studentManager    the rules for students
     * @param workshopManager   the rules for workshops
     * @param teamManager       the rules for teams
     * @param exportManager     the JSON exports
     * @param importManager     the CSV import
     */
    @Autowired
    public WorkshopSystemImpl(InstructorManager instructorManager, StudentManager studentManager,
                              WorkshopManager workshopManager, TeamManager teamManager,
                              ExportManager exportManager, ImportManager importManager) {
        this.instructorManager = instructorManager;
        this.studentManager = studentManager;
        this.workshopManager = workshopManager;
        this.teamManager = teamManager;
        this.exportManager = exportManager;
        this.importManager = importManager;
        LOGGER.info("Bean created: WorkshopSystemImpl");
    }

    /** Delegates to {@link InstructorManager#getInstructors()}. */
    @Override
    public List<Instructor> getInstructors() {
        return instructorManager.getInstructors();
    }

    /** Delegates to {@link InstructorManager#getInstructor(String)}. */
    @Override
    public Instructor getInstructor(String id) {
        return instructorManager.getInstructor(id);
    }

    /** Delegates to {@link StudentManager#getStudents()}. */
    @Override
    public List<Student> getStudents() {
        return studentManager.getStudents();
    }

    /** Delegates to {@link StudentManager#getStudent(String)}. */
    @Override
    public Student getStudent(String id) {
        return studentManager.getStudent(id);
    }

    /** Delegates to {@link WorkshopManager#getWorkshops()}. */
    @Override
    public List<Workshop> getWorkshops() {
        return workshopManager.getWorkshops();
    }

    /** Delegates to {@link WorkshopManager#getWorkshop(Integer)}. */
    @Override
    public Workshop getWorkshop(Integer id) {
        return workshopManager.getWorkshop(id);
    }

    /** Delegates to {@link TeamManager#getTeams()}. */
    @Override
    public List<Team> getTeams() {
        return teamManager.getTeams();
    }

    /** Delegates to {@link TeamManager#getTeam(Integer)}. */
    @Override
    public Team getTeam(Integer id) {
        return teamManager.getTeam(id);
    }

    /** Delegates to {@link InstructorManager#createInstructor(String, String, String)}. */
    @Override
    public Instructor createInstructor(String id, String name, String email) {
        return instructorManager.createInstructor(id, name, email);
    }

    /** Delegates to {@link StudentManager#createStudent(String, String, String)}. */
    @Override
    public Student createStudent(String id, String name, String email) {
        return studentManager.createStudent(id, name, email);
    }

    /** Delegates to {@link WorkshopManager#createWorkshop(String, String)}. */
    @Override
    public Workshop createWorkshop(String name, String description) {
        return workshopManager.createWorkshop(name, description);
    }

    /** Delegates to {@link WorkshopManager#associateWorkshopWithInstructor(Instructor, Workshop)}. */
    @Override
    public void associateWorkshopWithInstructor(Instructor instructor, Workshop workshop) {
        workshopManager.associateWorkshopWithInstructor(instructor, workshop);
    }

    /** Delegates to {@link TeamManager#createTeam(String, Workshop, List)}. */
    @Override
    public Team createTeam(String name, Workshop workshop, List<String> memberIds) {
        return teamManager.createTeam(name, workshop, memberIds);
    }

    /** Delegates to {@link StudentManager#getFreeStudents()}. */
    @Override
    public List<Student> getFreeStudents() {
        return studentManager.getFreeStudents();
    }

    /** Delegates to {@link TeamManager#getStudentsOfWorkshop(Integer)}. */
    @Override
    public List<Student> getStudentsOfWorkshop(Integer workshopId) {
        return teamManager.getStudentsOfWorkshop(workshopId);
    }

    /** Delegates to {@link TeamManager#getStudentsOfInstructor(String)}. */
    @Override
    public List<Student> getStudentsOfInstructor(String instructorId) {
        return teamManager.getStudentsOfInstructor(instructorId);
    }

    /** Delegates to {@link ExportManager#exportInstructors(File)}. */
    @Override
    public void exportInstructorsDataToJson(File targetFileName) {
        exportManager.exportInstructors(targetFileName);
    }

    /** Delegates to {@link ExportManager#exportStudents(File)}. */
    @Override
    public void exportStudentsDataToJson(File targetFileName) {
        exportManager.exportStudents(targetFileName);
    }

    /** Delegates to {@link ExportManager#exportTeams(File)}. */
    @Override
    public void exportTeamsDataToJson(File targetFileName) {
        exportManager.exportTeams(targetFileName);
    }

    /** Delegates to {@link ImportManager#importStudents(File)}. */
    @Override
    public List<Student> importStudentDataFromFile(File source) {
        return importManager.importStudents(source);
    }
}
