package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;

import java.util.Comparator;
import java.util.stream.IntStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Entity
public class Enrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private String motivation;
    private LocalDateTime enrollmentDateTime;
    @ManyToOne
    private Volunteer volunteer;
    @ManyToMany(fetch = FetchType.EAGER)
    private List<Shift> shifts = new ArrayList<>();


    // Enrollment just exists on its own, and is owned by Participation therefore we say that the participation attribute is mappedBy enrollment
    // Participation can exist or not (0..1)
    @OneToOne(mappedBy = "enrollment", fetch = FetchType.EAGER, orphanRemoval = true)
    private Participation participation;


    public Enrollment() {}

    public Enrollment(Volunteer volunteer, List<Shift> shifts, EnrollmentDto enrollmentDto) {
        setVolunteer(volunteer);
        setMotivation(enrollmentDto.getMotivation());
        setEnrollmentDateTime(LocalDateTime.now());

        if (shifts == null || shifts.isEmpty()) {
            throw new HEException(ENROLLMENT_REQUIRES_SHIFTS);
        }
        shifts.forEach(this::addShift);

        verifyInvariants();
    }

    public void update(EnrollmentDto enrollmentDto) {  
        setMotivation(enrollmentDto.getMotivation());

        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();
    }

    public void delete(){
        volunteer.removeEnrollment(this);
        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();
        shifts.forEach(shift -> shift.removeEnrollment(this));
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMotivation() {
        return motivation;
    }

    public void setMotivation(String motivation) {
        this.motivation = motivation;
    }

    public LocalDateTime getEnrollmentDateTime() {
        return enrollmentDateTime;
    }

    public void setEnrollmentDateTime(LocalDateTime enrollmentDateTime) {
        this.enrollmentDateTime = enrollmentDateTime;
    }

    public Activity getActivity() {
        return this.shifts.get(0).getActivity();
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }

    public void setVolunteer(Volunteer volunteer) {
        this.volunteer = volunteer;
        this.volunteer.addEnrollment(this);
    }

    public List<Shift> getShifts() {
        return new ArrayList<>(shifts);
    }

    public void addShift(Shift shift) {
        this.shifts.add(shift);
        shift.addEnrollment(this);
    }

    public Participation getParticipation() {
        return participation;
    }

    public void setParticipation(Participation participation) {
        this.participation = participation;
    }

    public void deleteParticipation() {
        this.participation = null;
    }


    private void verifyInvariants() {
        motivationIsRequired();
        shiftsBelongToSameActivity();
        shiftsCannotOverlap();
        enrollOnce();
        enrollBeforeDeadline();
    }

    private void motivationIsRequired() {
        if (this.motivation == null || this.motivation.trim().length() < 10) {
            throw new HEException(ENROLLMENT_REQUIRES_MOTIVATION);
        }
    }

    private void enrollOnce() {
        Activity activity = getActivity();

        boolean alreadyEnrolled = activity.getShifts().stream().flatMap(shift -> shift.getEnrollments().stream()).
            distinct().anyMatch(enrollment -> enrollment != this && enrollment.getVolunteer().getId().equals(this.volunteer.getId()));

        if (alreadyEnrolled) {
            throw new HEException(ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED);
        }
    }

    private void enrollBeforeDeadline() {
        if (this.enrollmentDateTime.isAfter(this.getActivity().getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void editOrDeleteEnrollmentBeforeDeadline() {
        if (LocalDateTime.now().isAfter(this.getActivity().getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void shiftsBelongToSameActivity() {
        if (this.shifts.stream().anyMatch(shift -> shift.getActivity() != this.getActivity())) {
            throw new HEException(ENROLLMENT_SHIFTS_MUST_BELONG_TO_SAME_ACTIVITY);
        }
    }

    private void shiftsCannotOverlap() {
        if (this.shifts == null || this.shifts.size() < 2) {
            return;
        }

        List<Shift> sortedShifts = this.shifts.stream()
            .sorted(Comparator.comparing(Shift::getStartTime))
            .toList();

        boolean hasOverlap = IntStream.range(0, sortedShifts.size() - 1)
            .anyMatch(i ->
                sortedShifts.get(i + 1).getStartTime().isBefore(sortedShifts.get(i).getEndTime())
            );

        if (hasOverlap) {
            throw new HEException(ENROLLMENT_SHIFTS_CANNOT_OVERLAP);
        }
    }
}
