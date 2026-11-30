package patmal.workshops.student.impl.logic.manager;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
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
 * The rules for teams: creating them (registered workshop, existing and distinct members, a
 * student in one team only), finding them, and the queries that go through the teams
 * (the students of a workshop, the students of an instructor).
 * <p>
 * Keeps no data: everything is read from and saved to the {@link WorkshopRepository}.
 */
@Component
public class TeamManager {

    private static final Logger LOGGER = LogManager.getLogger(TeamManager.class);

    private final WorkshopRepository repository;
    private final WorkshopManager workshopManager;

    /**
     * @param repository      where the teams (and their students) are stored
     * @param workshopManager resolves the workshop of a new team
     */
    @Autowired
    public TeamManager(WorkshopRepository repository, WorkshopManager workshopManager) {
        this.repository = repository;
        this.workshopManager = workshopManager;
        LOGGER.info("Bean created: TeamManager");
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
     *         - Any student ID in memberIds doesn't exist (a null ID included)
     *         - memberIds contains duplicate IDs
     *         - Any student in memberIds is already in a team
     *         - The workshop is not registered in this system
     */
    public Team createTeam(String name, Workshop workshop, List<String> memberIds) {
        requireNonNull(LOGGER, name, "Team name cannot be null");
        requireNonNull(LOGGER, memberIds, "Member IDs list cannot be null");

        // Validation phase - check all conditions BEFORE modifying any state

        WorkshopImpl registeredWorkshop = workshopManager.requireRegistered(workshop);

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
