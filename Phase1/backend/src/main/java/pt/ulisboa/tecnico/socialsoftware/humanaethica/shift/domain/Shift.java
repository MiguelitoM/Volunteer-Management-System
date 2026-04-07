package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Entity
@Table(name = "shift")
public class Shift {
    private static final int MIN_TEXT_SIZE = 20;
    private static final int MAX_TEXT_SIZE = 200;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer participantsLimit;
    private String location;

    @ManyToOne
    private Activity activity;

    @ManyToMany(mappedBy = "shifts", fetch = FetchType.EAGER)
    private List<Enrollment> enrollments = new ArrayList<>();

    // Shift just exists and is owned/referenced by Participations
    @OneToMany(mappedBy = "shift", orphanRemoval = true)
    private List<Participation> participations = new ArrayList<>();

    public Shift() {}

    public Shift(Activity activity, ShiftDto shiftDto) {
        setStartTime(DateHandler.toLocalDateTime(shiftDto.getStartTime()));
        setEndTime(DateHandler.toLocalDateTime(shiftDto.getEndTime()));
        setParticipantsLimit(shiftDto.getParticipantsLimit());
        setLocation(shiftDto.getLocation());
        setActivity(activity);

        verifyInvariants();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDateTime getStartTime() { 
        return startTime; 
    }

    public void setStartTime(LocalDateTime startTime) { 
        this.startTime = startTime; 
    }

    public LocalDateTime getEndTime() { 
        return endTime; 
    }

    public void setEndTime(LocalDateTime endTime) { 
        this.endTime = endTime; 
    }

    public Integer getParticipantsLimit() { 
        return participantsLimit; 
    }

    public void setParticipantsLimit(Integer participantsLimit) { 
        this.participantsLimit = participantsLimit; 
    }


    public String getLocation() { 
        return location; 
    }

    public void setLocation(String location) { 
        this.location = location; 
    }

    public Activity getActivity() { 
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
        if (activity != null) {
            activity.addShift(this);
        }
    }

    public List<Enrollment> getEnrollments() {
        return new ArrayList<>(enrollments);
    }

    public void addEnrollment(Enrollment enrollment) {
        this.enrollments.add(enrollment);
    }

    public void removeEnrollment(Enrollment enrollment) {
        this.enrollments.remove(enrollment);
    }


    public List<Participation> getParticipations() {
         return new ArrayList<>(participations);
    }

    // Volunteers are the ones participating in the participations
    public int getNumberOfParticipatingVolunteers() {
        return this.participations.size();
    }


    public void addParticipation(Participation participation) {
        this.participations.add(participation);
    }

    public void removeParticipation(Participation participation) {
        this.participations.remove(participation);
    }

  

    private void verifyInvariants() {
        startTimeIsRequired();
        endTimeIsRequired();
        participantsLimitIsRequired();
        participantsLimitMustBePositive();
        locationIsRequired();
        locationTextSizeIsValid();
        startBeforeEnd();
        shiftWithinActivityDates();
        activityMustBeApproved();
        activityIsNotOverbooked();
    }

    private void startBeforeEnd() {
        if (!this.startTime.isBefore(this.endTime)) {
            throw new HEException(SHIFT_START_AFTER_END, this.startTime.toString(), this.endTime.toString());
        }
    }

    private void startTimeIsRequired() {
        if (this.startTime == null) {
            throw new HEException(SHIFT_INVALID_DATE, "start date");
        }
    }

    private void endTimeIsRequired() {
        if (this.endTime == null) {
            throw new HEException(SHIFT_INVALID_DATE, "ending date");
        }
    }

    private void participantsLimitIsRequired() {
        if (this.participantsLimit == null) {
            throw new HEException(SHIFT_REQUIRES_PARTICIPANTS_LIMIT);
        }
    }

    private void locationIsRequired() {
        if (this.location == null || this.location.trim().isEmpty()) {
            throw new HEException(SHIFT_REQUIRES_LOCATION, this.location);
        }
    }

    private void locationTextSizeIsValid() {
        int textSize = this.location.trim().length();
        if (textSize < MIN_TEXT_SIZE || textSize > MAX_TEXT_SIZE) {
            throw new HEException(SHIFT_LOCATION_INVALID, this.location);
        }
    }

    private void shiftWithinActivityDates() {
        if (startTime.isBefore(activity.getStartingDate()) ||
            endTime.isAfter(activity.getEndingDate())) {
            throw new HEException(SHIFT_OUTSIDE_ACTIVITY_PERIOD,
                startTime.toString(), endTime.toString(),
                activity.getStartingDate().toString(), activity.getEndingDate().toString());
        }
    }

    private void participantsLimitMustBePositive() {
        if (this.participantsLimit <= 0) {
            throw new HEException(SHIFT_PARTICIPANTS_LIMIT_INVALID);
        }
    } 

    private void activityMustBeApproved() {
        if (this.activity.getState() != Activity.State.APPROVED) {
            throw new HEException(SHIFT_ACTIVITY_NOT_APPROVED);
        }
    }

    private void activityIsNotOverbooked() {
        int alreadyBooked = this.activity.getAlreadyBookedNum();
        // Already includes this shift

        if (alreadyBooked > this.activity.getParticipantsNumberLimit()) {
            throw new HEException(SHIFT_EXCEEDS_ACTIVITY_PARTICIPANTS_LIMIT, 
                alreadyBooked, this.activity.getParticipantsNumberLimit());
        }
    }
}