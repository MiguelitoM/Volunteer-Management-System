package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.EnrollmentRepository


@DataJpaTest
class GetParticipationsByActivityServiceTest extends SpockTest {
    def activity
    def otherActivity
    def shift
    def otherShift
    def volunteerOne
    def volunteerTwo
    def enrollmentOne
    def otherEnrollmentOne
    def enrollmentTwo
    def participationDto1
    def participationDto2


    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,ACTIVITY_DESCRIPTION_1,
                NOW.plusDays(1), NOW.plusDays(2), NOW.plusDays(3), null)


        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)

        def shiftDto = createShiftDto(DateHandler.toISOString(NOW.plusDays(2)), DateHandler.toISOString(NOW.plusDays(3)), PARTICIPANTS_LIMIT_3, SHIFT_LOCATION_1, activity.id)
        shift = new Shift(activity, shiftDto)
        shiftRepository.save(shift)

        otherShift = new Shift(otherActivity, shiftDto)
        shiftRepository.save(otherShift)

        volunteerOne = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        volunteerTwo = createVolunteer(USER_2_NAME, USER_2_USERNAME, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)

        enrollmentOne = createEnrollmentShifts(volunteerOne, [shift], ENROLLMENT_MOTIVATION_1)
        otherEnrollmentOne = createEnrollmentShifts(volunteerOne, [otherShift], ENROLLMENT_MOTIVATION_1)
        enrollmentTwo = createEnrollmentShifts(volunteerTwo, [shift], ENROLLMENT_MOTIVATION_2)

         // Move time forward (forwarded 6 days)
        activity.setApplicationDeadline(NOW.minusDays(5))
        activity.setStartingDate(NOW.minusDays(4))
        activity.setEndingDate(NOW.minusDays(3))
        activityRepository.save(activity)
        otherActivity.setApplicationDeadline(NOW.minusDays(5))
        otherActivity.setStartingDate(NOW.minusDays(4))
        otherActivity.setEndingDate(NOW.minusDays(3))
        activityRepository.save(otherActivity)

        shift.startTime = NOW.minusDays(4)              // Shift time is directly in LocalDateTime
        shift.endTime = NOW.minusDays(3)
        shiftRepository.save(shift)
        otherShift.startTime = NOW.minusDays(4)              // Shift time is directly in LocalDateTime
        otherShift.endTime = NOW.minusDays(3)
        shiftRepository.save(shift)
        

        participationDto1 = new ParticipationDto()
        participationDto1.memberRating = 1
        participationDto1.memberReview = MEMBER_REVIEW
        participationDto2 = new ParticipationDto()
        participationDto2.memberRating = 2
        participationDto2.memberReview  = MEMBER_REVIEW


    }

    def "get two participations of the same shift"() {
        given:
        createParticipation(enrollmentOne, shift, participationDto1)
        createParticipation(enrollmentTwo, shift, participationDto2)

        when:
        def participations = participationService.getParticipationsByActivity(activity.id)

        then:
        participations.size() == 2
        participations.get(0).memberRating == 1
        participations.get(1).memberRating == 2
    }

    def "get one participation of a shift"() {
        given:
        createParticipation(enrollmentOne, shift, participationDto1)
        createParticipation(otherEnrollmentOne, otherShift, participationDto1)

        when:
        def participations = participationService.getParticipationsByActivity(activity.id)

        then:
        participations.size() == 1
        participations.get(0).memberRating == 1
    }

    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        participationService.getParticipationsByActivity(activityId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        activityId || errorMessage
        null       || ErrorMessage.ACTIVITY_NOT_FOUND
        222        || ErrorMessage.ACTIVITY_NOT_FOUND
    }



    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
