package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto;

import java.util.ArrayList;
import java.util.List;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

public class EnrollmentDto {
    private Integer id;
    private Integer activityId;
    private Integer volunteerId;
    private String volunteerName;
    private String motivation;
    private String enrollmentDateTime;
    private boolean isParticipating;
    private List<Integer> shiftIds = new ArrayList<>();
    private Integer participationId;


    public EnrollmentDto() {}

    public EnrollmentDto(Enrollment enrollment) {
        this.id = enrollment.getId();
        this.activityId = enrollment.getActivity().getId();
        this.volunteerId = enrollment.getVolunteer().getId();
        this.volunteerName = enrollment.getVolunteer().getName();
        this.motivation = enrollment.getMotivation();
        this.enrollmentDateTime = DateHandler.toISOString(enrollment.getEnrollmentDateTime());

        // true if at least one shift contains a participation from this enrollment's volunteer
        // (iterates through all shifts and for each shift iterates through all participations to check)
        this.isParticipating = enrollment.getShifts().stream()
                .anyMatch(shift -> shift.getParticipations().stream()
                .anyMatch(participation -> participation.getVolunteer().getId().equals(enrollment.getVolunteer().getId())));

        this.shiftIds = enrollment.getShifts().stream().map(Shift::getId).toList();

        // Protected against null pointer exception in case there is no participation
        this.participationId = enrollment.getParticipation() != null ? enrollment.getParticipation().getId() : null;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getActivityId() {
        return activityId;
    }

    public void setActivityId(Integer activityId) {
        this.activityId = activityId;
    }

    public Integer getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(Integer volunteerId) {
        this.volunteerId = volunteerId;
    }

    public String getVolunteerName() {
        return volunteerName;
    }

    public void setVolunteerName(String volunteerName) {
        this.volunteerName = volunteerName;
    }

    public String getMotivation() {
        return motivation;
    }

    public void setMotivation(String motivation) {
        this.motivation = motivation;
    }

    public String getEnrollmentDateTime() {
        return enrollmentDateTime;
    }

    public void setEnrollmentDateTime(String enrollmentDateTime) {
        this.enrollmentDateTime = enrollmentDateTime;
    }

    public boolean isParticipating() {
        return isParticipating;
    }

    public void setParticipating(boolean participating) {
        isParticipating = participating;
    }

    public List<Integer> getShiftIds() {
        return shiftIds;
    }

    public Integer getParticipationId() {
        return participationId;
    }
}
