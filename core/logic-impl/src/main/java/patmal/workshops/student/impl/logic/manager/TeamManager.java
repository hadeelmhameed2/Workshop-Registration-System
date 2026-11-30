package patmal.workshops.student.impl.logic.manager;

import jakarta.annotation.PostConstruct;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.logic.repository.WorkshopRepository;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static patmal.workshops.student.impl.logic.manager.Validation.rejected;
import static patmal.workshops.student.impl.logic.manager.Validation.requireNonNull;

/**
 * The rules for teams: creating them (registered workshop that has an instructor, existing and
 * distinct members, a student in one team only, the team size and the students-per-instructor
 * limits), finding them, and the queries that go through the teams (the students of a workshop,
 * the students of an instructor).
 * <p>
 * The limits are settings, read from {@code application.properties}:
 * <ul>
 *   <li>{@code team.min-students} / {@code team.max-students}: the number of members of a team</li>
 *   <li>{@code instructor.max-students}: the number of students an instructor may have, counted
 *       over all the teams of all the instructor's workshops</li>
 * </ul>
 * They are checked once when the bean is created (see {@link #checkSettings()}).
 * <p>
 * Keeps no data: everything is read from and saved to the {@link WorkshopRepository}.
 */
@Component
public class TeamManager {

    private static final Logger LOGGER = LogManager.getLogger(TeamManager.class);

    private final WorkshopRepository repository;
    private final WorkshopManager workshopManager;

    private final int minTeamSize;
    private final int maxTeamSize;
    private final int maxStudentsPerInstructor;

    /**
     * @param repository               where the teams (and their students) are stored
     * @param workshopManager          resolves the workshop of a new team
     * @param minTeamSize              the fewest members a team may have ({@code team.min-students})
     * @param maxTeamSize              the most members a team may have ({@code team.max-students})
     * @param maxStudentsPerInstructor the most students an instructor may have, over all the
     *                                 instructor's workshops ({@code instructor.max-students})
     */
    @Autowired
    public TeamManager(WorkshopRepository repository, WorkshopManager workshopManager,
                       @Value("${team.min-students:1}") int minTeamSize,
                       @Value("${team.max-students:3}") int maxTeamSize,
                       @Value("${instructor.max-students:5}") int maxStudentsPerInstructor) {
        this.repository = repository;
        this.workshopManager = workshopManager;
        this.minTeamSize = minTeamSize;
        this.maxTeamSize = maxTeamSize;
        this.maxStudentsPerInstructor = maxStudentsPerInstructor;
        LOGGER.info("Bean created: TeamManager (team.min-students={}, team.max-students={}, instructor.max-students={})",
                minTeamSize, maxTeamSize, maxStudentsPerInstructor);
    }

    /**
     * Checks that the settings make sense, once the bean is created. A wrong setting throws, so the
     * container fails to start instead of running with rules that can never be satisfied.
     *
     * @throws IllegalStateException if team.min-students is less than 1, team.max-students is less
     *                               than team.min-students, instructor.max-students is less than 1,
     *                               or instructor.max-students is less than team.min-students (then
     *                               not even the smallest team could ever be created)
     */
    @PostConstruct
    void checkSettings() {
        if (minTeamSize < 1) {
            throw invalidSettings("team.min-students must be at least 1, but is " + minTeamSize);
        }
        if (maxTeamSize < minTeamSize) {
            throw invalidSettings("team.max-students (" + maxTeamSize
                    + ") must not be less than team.min-students (" + minTeamSize + ")");
        }
        if (maxStudentsPerInstructor < 1) {
            throw invalidSettings("instructor.max-students must be at least 1, but is " + maxStudentsPerInstructor);
        }
        if (maxStudentsPerInstructor < minTeamSize) {
            throw invalidSettings("instructor.max-students (" + maxStudentsPerInstructor
                    + ") must not be less than team.min-students (" + minTeamSize
                    + "), or no team could ever be created");
        }
    }

    /**
     * Returns the exception that reports wrong settings, for the caller to throw. It is not logged
     * here: whoever starts the container reports it (Main logs it, the bridge passes it on).
     * The message does not name the file, because a setting can also come from a system property.
     */
    private static IllegalStateException invalidSettings(String problem) {
        return new IllegalStateException("Invalid settings: " + problem);
    }

    /**
     * Returns a defensive copy of all teams.
     *
     * @return a list containing all teams in the system, in creation order
     */
    public List<Team> getTeams() {
        return new ArrayList<>(repository.findAllTeams());
    }

    /**
     * Retrieves a team by ID.
     *
     * @param id the team ID
     * @return the team with the given ID, or null if not found
     */
    public Team getTeam(Integer id) {
        return repository.findTeamById(id).orElse(null);
    }

    /**
     * Creates a new team with the given members and associates it with a workshop.
     * Performs comprehensive validation before modifying any state, and takes the team id
     * only after all validation passed, so a rejected team uses up no id.
     *
     * @param name      the name of the team
     * @param workshop  the workshop this team participates in
     * @param memberIds the list of student IDs that will be team members
     * @return the created team
     * @throws NullPointerException     if name, workshop or memberIds is null
     * @throws IllegalArgumentException if:
     *         - The workshop is not registered in this system
     *         - The workshop has no instructor
     *         - memberIds has fewer members than team.min-students or more than team.max-students
     *         - memberIds contains duplicate IDs
     *         - Any student ID in memberIds doesn't exist (a null ID included)
     *         - Any student in memberIds is already in a team
     *         - The instructor of the workshop would get more than instructor.max-students
     *           students, counted over all the instructor's workshops
     */
    public Team createTeam(String name, Workshop workshop, List<String> memberIds) {
        requireNonNull(LOGGER, name, "Team name cannot be null");
        requireNonNull(LOGGER, memberIds, "Member IDs list cannot be null");

        // Validation phase - check all conditions BEFORE modifying any state

        WorkshopImpl registeredWorkshop = workshopManager.requireRegistered(workshop);

        // A team can only register to a workshop that has an instructor (a fixed rule)
        Instructor instructor = registeredWorkshop.getInstructor();
        if (instructor == null) {
            throw rejected(LOGGER, "Workshop " + registeredWorkshop.getId()
                    + " has no instructor: a team can only register to a workshop that has one");
        }

        // Team size, from the settings
        int teamSize = memberIds.size();
        if (teamSize < minTeamSize) {
            throw rejected(LOGGER, "A team needs at least " + minTeamSize + " students (team.min-students), but "
                    + teamSize + " were given");
        }
        if (teamSize > maxTeamSize) {
            throw rejected(LOGGER, "A team can have at most " + maxTeamSize + " students (team.max-students), but "
                    + teamSize + " were given: " + memberIds);
        }

        // Check for duplicate member IDs
        if (memberIds.size() != memberIds.stream().distinct().count()) {
            throw rejected(LOGGER, "Member IDs list contains duplicates: " + memberIds);
        }

        // Collect all student objects and validate they exist and are free
        List<StudentImpl> teamMembers = new ArrayList<>();
        for (String memberId : memberIds) {
            Optional<StudentImpl> found = repository.findStudentById(memberId);
            if (found.isEmpty()) {
                throw rejected(LOGGER, "Student with ID '" + memberId + "' does not exist");
            }
            StudentImpl student = found.get();
            if (student.getTeamName() != null) {
                throw rejected(LOGGER, "Student with ID '" + memberId + "' is already in a team");
            }
            teamMembers.add(student);
        }

        // Students per instructor, from the settings: over ALL the instructor's workshops.
        // The members are distinct and free (checked above), so none of them is counted already.
        int currentStudents = getStudentsOfInstructor(instructor.getId()).size();
        if (currentStudents + teamSize > maxStudentsPerInstructor) {
            throw rejected(LOGGER, "Instructor '" + instructor.getId() + "' can have at most "
                    + maxStudentsPerInstructor + " students (instructor.max-students): has " + currentStudents
                    + ", and the team would add " + teamSize);
        }

        // All validation passed - only now an id is used up and the state is changed
        Integer teamId = repository.nextTeamId();

        TeamImpl team = new TeamImpl(teamId, name, new ArrayList<>(teamMembers), registeredWorkshop);
        repository.saveTeam(team);

        // Link each student to the team, and store the change
        for (StudentImpl student : teamMembers) {
            student.setTeam(team);
            repository.saveStudent(student);
        }

        LOGGER.info("Created team {} ({}) in workshop {} with students {}",
                teamId, name, registeredWorkshop.getId(), memberIds);
        return team;
    }

    /**
     * Returns all students enrolled in teams associated with a specific workshop.
     * Returns an empty list if the workshop doesn't exist or has no teams.
     *
     * @param workshopId the ID of the workshop
     * @return a defensive copy of the list of students in teams for this workshop
     */
    public List<Student> getStudentsOfWorkshop(Integer workshopId) {
        if (!repository.existsWorkshopById(workshopId)) {
            return new ArrayList<>();
        }

        List<Student> workshopStudents = new ArrayList<>();
        for (TeamImpl team : repository.findAllTeams()) {
            if (team.getWorkshop().getId().equals(workshopId)) {
                workshopStudents.addAll(team.getStudents());
            }
        }
        return workshopStudents;
    }

    /**
     * Returns all students enrolled in workshops taught by a specific instructor.
     * Returns an empty list if the instructor doesn't exist or has no students.
     *
     * @param instructorId the ID of the instructor
     * @return a defensive copy of the list of students for this instructor's workshops
     */
    public List<Student> getStudentsOfInstructor(String instructorId) {
        Optional<InstructorImpl> instructor = repository.findInstructorById(instructorId);
        if (instructor.isEmpty()) {
            return new ArrayList<>();
        }

        List<Student> instructorStudents = new ArrayList<>();
        for (Workshop workshop : instructor.get().getWorkshops()) {
            instructorStudents.addAll(getStudentsOfWorkshop(workshop.getId()));
        }
        return instructorStudents;
    }
}
