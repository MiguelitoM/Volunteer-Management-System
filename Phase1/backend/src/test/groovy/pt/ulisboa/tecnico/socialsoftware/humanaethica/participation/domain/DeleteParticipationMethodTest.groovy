package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.dto.ActivityDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.institution.domain.Institution
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.theme.domain.Theme
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto

import java.time.LocalDateTime

@DataJpaTest
class DeleteParticipationMethodTest extends SpockTest {
    Institution institution = Mock()
    Theme theme = Mock()
    Activity otherActivity = Mock()

    def activity
    def volunteer
    def otherVolunteer
    def shift
    def otherShift
    def enrollment
    def otherEnrollment
    def participation
    def otherParticipation
    def participationDto

    def setup() {
        otherActivity.getName() >> ACTIVITY_NAME_2
        theme.getState() >> Theme.State.APPROVED
        institution.getActivities() >> [otherActivity]
        given: "an activity"
        def themes = [theme]

        def activityDto
        activityDto = new ActivityDto()
        activityDto.name = ACTIVITY_NAME_1
        activityDto.region = ACTIVITY_REGION_1
        activityDto.participantsNumberLimit = 5
        activityDto.description = ACTIVITY_DESCRIPTION_1
        activityDto.applicationDeadline = DateHandler.toISOString(NOW.plusDays(1))
        activityDto.startingDate = DateHandler.toISOString(NOW.plusDays(2))
        activityDto.endingDate = DateHandler.toISOString(NOW.plusDays(3))
        activity = new Activity(activityDto, institution, themes)

        and: 
        volunteer = createVolunteer(USER_1_NAME, USER_1_PASSWORD, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        otherVolunteer = createVolunteer(USER_2_NAME, USER_2_PASSWORD, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)

        and:
        def shiftDto = new ShiftDto()
        shiftDto.startTime = DateHandler.toISOString(NOW.plusDays(2))
        shiftDto.endTime = DateHandler.toISOString(NOW.plusDays(3))
        shiftDto.location = SHIFT_LOCATION_1
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_3
        shift = new Shift(activity, shiftDto)

        and: 
        enrollment = createEnrollmentShifts(volunteer, [shift], ENROLLMENT_MOTIVATION_1)
        otherEnrollment = createEnrollmentShifts(otherVolunteer, [shift], ENROLLMENT_MOTIVATION_2)

        // Move time forward now that enrollment is created (forwarded 6 days) 
        activity.setApplicationDeadline(NOW.minusDays(5))
        activity.setStartingDate(NOW.minusDays(4))
        activity.setEndingDate(NOW.minusDays(3))
        shift.startTime = NOW.minusDays(4)              // Shift time is directly in LocalDateTime
        shift.endTime = NOW.minusDays(3)
        
        and: "a participation"
        participationDto = new ParticipationDto()
        participationDto.memberRating = 4
        participationDto.memberReview= MEMBER_REVIEW
        participationDto.volunteerRating= 5
        participationDto.volunteerReview= VOLUNTEER_REVIEW

        participation = new Participation(enrollment, shift, participationDto)

    }

    def "delete participation"() {
        when: "a participation is deleted"
        participation.delete()

        then: "checks results"
        shift.getParticipations().size() == 0
        enrollment.getParticipation() == null
        enrollment.getParticipation() == null
    }

    def "delete one of multiple participations in shift"() {
        given: "another participation for the same shift"
        otherParticipation = new Participation(otherEnrollment, shift, participationDto)

        when: "one participation is deleted"
        participation.delete()

        then: "the other participation remains"
        shift.getParticipations().size() == 1
        shift.getParticipations().contains(otherParticipation)
    }

    def "delete one of multiple participations in volunteer"() {
        given: "another participation for the same volunteer"
        def themes = [theme]
        def activityDto
        activityDto = new ActivityDto()
        activityDto.name = ACTIVITY_NAME_1
        activityDto.region = ACTIVITY_REGION_1
        activityDto.participantsNumberLimit = 5
        activityDto.description = ACTIVITY_DESCRIPTION_1
        activityDto.applicationDeadline = DateHandler.toISOString(NOW.plusDays(1))
        activityDto.startingDate = DateHandler.toISOString(NOW.plusDays(2))
        activityDto.endingDate = DateHandler.toISOString(NOW.plusDays(3))
        def otherActivity = new Activity(activityDto, institution, themes)

        def shiftDto = new ShiftDto()
        shiftDto.startTime = DateHandler.toISOString(NOW.plusDays(2))
        shiftDto.endTime = DateHandler.toISOString(NOW.plusDays(3))
        shiftDto.location = SHIFT_LOCATION_1
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_3
        otherShift = new Shift(otherActivity, shiftDto)

        otherEnrollment = createEnrollmentShifts(volunteer, [otherShift], ENROLLMENT_MOTIVATION_2)

        // Move time forward now that enrollment is created (forwarded 6 days) 
        otherActivity.setApplicationDeadline(NOW.minusDays(5))
        otherActivity.setStartingDate(NOW.minusDays(4))
        otherActivity.setEndingDate(NOW.minusDays(3))
        otherShift.startTime = NOW.minusDays(4)              // Shift time is directly in LocalDateTime
        otherShift.endTime = NOW.minusDays(3)

        participationDto = new ParticipationDto()
        participationDto.memberRating = 4
        participationDto.memberReview= MEMBER_REVIEW
        participationDto.volunteerRating= 5
        participationDto.volunteerReview= VOLUNTEER_REVIEW
        otherParticipation = new Participation(otherEnrollment, otherShift, participationDto)


        when: "one participation is deleted"
        participation.delete()

        then: "the other participation remains"
        otherEnrollment.getParticipation() == otherParticipation
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}